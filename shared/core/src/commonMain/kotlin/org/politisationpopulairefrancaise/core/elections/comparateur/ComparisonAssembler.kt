package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.CandidateVotes
import org.politisationpopulairefrancaise.core.decider.ComparatorGrid
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.decider.Pacte
import org.politisationpopulairefrancaise.core.decider.PacteBoard
import org.politisationpopulairefrancaise.core.decider.PacteFollowUp
import org.politisationpopulairefrancaise.core.decider.PacteStatus
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.elections.justice.JusticeDomain
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.core.elections.paroles.StatementCatalog
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Correction
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.PoliticalParty
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.PublicRole
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VotePosition
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentCatalog
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentHistory
import org.politisationpopulairefrancaise.core.voir.parties
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentLinks
import org.politisationpopulairefrancaise.core.voir.parlement.Position as BallotPosition

/** A candidate as the comparator names them: the sheet of « Voir », its name, its function and its party in words. */
data class ComparisonCandidate(
    val address: ContentAddress,
    val name: String,
    val function: String?,
    val party: PoliticalParty?,
)

/**
 * Everything the comparison of one ballot reads, already on the device: the comparator of « Décider » ([sheet],
 * with its positions in [decider]), the persons, parties and facts of « Voir », the Constitution Citoyenne et
 * Démocratique, the nominal votes of the mandates in course ([parliament]), the votes of the parties over the
 * years ([partyVotes], null while the history is not on the device) and the official results.
 */
class ComparisonSources(
    val sheet: ComparatorSheet,
    val decider: DeciderCatalog,
    val voir: VoirCatalog,
    val nowSeconds: Long,
    val results: ElectionResultsSource = ElectionResultsSource.NONE,
    val parliament: ParliamentCatalog? = null,
    val partyVotes: Map<ContentAddress, CandidateVotes>? = null,
    /** The published polls, each with its legal mentions. */
    val polls: PublishedPollsSource = PublishedPollsSource.NONE,
    /** The parties a person belonged to over the years; none until the model of the candidate block is plugged in. */
    val memberships: PartyMembershipsSource = PartyMembershipsSource.NONE,
    /** The plain statements and the changes of position of the ballots block (`core/elections/paroles`). */
    val statements: StatementCatalog = StatementCatalog.EMPTY,
    /** The domains of the cases and the public accusations; none until the ballots block provides them. */
    val justice: JusticeSource = JusticeSource.NONE,
    /** The curve of the voting intentions; none until the polls are on the device. */
    val trend: PollTrendSource = PollTrendSource.NONE,
    /** The criteria whose format the ballots block is still writing (money and interests, activity, candidacy…). */
    val pending: PendingFormatsSource = PendingFormatsSource.NONE,
    /** The identified press mentions, by person and criterion; none until the type of content exists. */
    val press: PressMentionsSource = PressMentionsSource.NONE,
    /** The catalog of the themes of the programme: the list changes there, never in the screens. */
    val programme: ProgrammeCatalog = ProgrammeCatalog.DEFAULT,
) {
    val today: CivilDate get() = CivilDate.fromEpochSeconds(nowSeconds)

    /** The round whose freeze holds now (from 0 h the day before the first voting day to the closing), if any. */
    val frozenRound: ElectionRound? get() = sheet.frozenRound(nowSeconds)

    /** The Constitution Citoyenne et Démocratique sent for this ballot, when there is one. */
    val pacte: Pacte? get() = decider.pactes.firstOrNull { it.election.id == sheet.election.id && it.status != PacteStatus.PROPOSED }

    val tree: CriteriaTree by lazy { CriteriaTree.of(sheet, pacte, programme) }

    /**
     * Every candidate of the ballot, in alphabetical order of the names (accents, case and the [EXEMPLE] marker
     * aside), never in any other order: no ranking, no preselection.
     */
    val candidates: List<ComparisonCandidate> by lazy {
        sheet.candidates.distinct().map { address ->
            val person = voir.person(address)
            ComparisonCandidate(address, person?.name ?: address.identifier, person?.function, person?.let(voir::partyOf))
        }.sortedWith(compareBy<ComparisonCandidate>({ PacteBoard.sortKey(it.name) }, { it.address.toString() }))
    }
}

/** One line of the result: one criterion, one cell per candidate, in the order of the candidates. */
class CriterionRow(val criterion: Criterion, val cells: List<ComparisonCell>) {
    fun cell(candidate: ContentAddress): ComparisonCell? = cells.firstOrNull { it.candidate == candidate }

    /**
     * The official figures of the candidates are not all the same. A line that compares no figure (the votes of
     * the parties, ballot by ballot) always « differs »: it is never hidden.
     */
    val differs: Boolean
        get() {
            val keys = cells.map { it.comparable }
            return keys.any { it == null } || keys.distinct().size > 1
        }
}

/** One family of the result. */
class FamilyComparison(val family: CriterionFamily, val rows: List<CriterionRow>) {
    /** « Seulement les différences » exists for the official figures only; elsewhere every line stays. */
    fun rows(onlyDifferences: Boolean): List<CriterionRow> =
        if (onlyDifferences && family.officialFigures) rows.filter { it.differs } else rows
}

/**
 * The comparison: the candidates chosen, in alphabetical order, with the same criteria in the same order for each
 * (cahier des charges, 9.2). Nothing here adds up, ranks or scores anyone.
 */
class Comparison(
    val candidates: List<ComparisonCandidate>,
    val families: List<FamilyComparison>,
    val period: ComparisonPeriod,
    val today: CivilDate,
    /** Set while the freeze of the eve and of the day of the vote holds: nothing new is shown meanwhile. */
    val frozenRound: ElectionRound?,
) {
    fun family(family: CriterionFamily): FamilyComparison? = families.firstOrNull { it.family == family }
}

/**
 * The freeze of the eve and of the day of the vote (code électoral, article L. 49; D-117), applied on the device:
 * while it holds, a content first published since it began is held back until the polling stations close. It
 * never holds back a correction (a new version of a content published before, or a content that says it was
 * corrected since), never restores a content that was withdrawn, and a right of reply is never a content of the
 * comparison: it is always shown where it was published.
 */
object ElectionFreeze {
    /** The civil day the freeze of [round] begins, Paris time. */
    fun firstDay(round: ElectionRound): CivilDate = ParisTime.dateOf(ParisTime.epochDayOf(round.firstDay) - 1)

    fun holdsBack(article: Article, corrections: List<Correction>, round: ElectionRound?): Boolean {
        if (round == null) return false
        val published = article.publishedAt
        if (published != null) return published >= round.freezeStart
        if (article.updatedAt < round.freezeStart) return false
        // Without its first date, a version written during the freeze is new unless it says it corrects something.
        val day = firstDay(round)
        return corrections.none { it.date >= day }
    }
}

/** Fills the cells of a comparison from what is already published; it never writes a word of its own. */
object ComparisonAssembler {
    /** A cell lists at most this many ballots; the rest is one touch away on the sheets of « Voir ». */
    const val MAX_LINES: Int = 200

    /** The comparison of [selection], or null while it has fewer than two candidates. */
    fun assemble(sources: ComparisonSources, selection: ComparisonSelection): Comparison? {
        val chosen = sources.candidates.filter { it.address in selection.candidates }
        if (chosen.size < ComparisonSelection.MIN_CANDIDATES) return null
        val builder = Builder(sources, selection.period)
        val families = sources.tree.families.mapNotNull { node ->
            val rows = node.all.filter { it.id in selection.criteria }.map { criterion ->
                CriterionRow(criterion, chosen.map { builder.cell(it.address, criterion) })
            }
            if (rows.isEmpty()) null else FamilyComparison(node.family, rows)
        }
        return Comparison(chosen, families, selection.period, sources.today, sources.frozenRound)
    }

    private class Builder(private val s: ComparisonSources, private val period: ComparisonPeriod) {
        private val today = s.today
        private val round = s.frozenRound

        private val grid: ComparatorGrid by lazy {
            ComparatorGrid.build(s.sheet, s.decider.positions.filterNot { ElectionFreeze.holdsBack(it.article, emptyList(), round) }) { s.voir.person(it)?.name }
        }

        private val board: PacteBoard? by lazy {
            s.pacte?.let { pacte ->
                PacteBoard.build(
                    pacte = pacte,
                    engagements = s.decider.engagements.filterNot { ElectionFreeze.holdsBack(it.article, it.corrections, round) },
                    nameOf = { s.voir.person(it)?.name },
                    followUps = emptyList<PacteFollowUp>(),
                    today = today,
                )
            }
        }

        private fun inPeriod(date: CivilDate?): Boolean = date != null && date <= today && period.covers(date, today)

        private fun facts(candidate: ContentAddress, kind: FactKind): List<Fact> =
            s.voir.factsAbout(candidate, kind).filter { candidate in it.persons && inPeriod(it.date) && !ElectionFreeze.holdsBack(it.article, it.corrections, round) }

        private fun empty(candidate: ContentAddress, criterion: Criterion, reason: EmptyReason, attribution: Attribution = Attribution.PERSON) =
            ComparisonCell(candidate, criterion, empty = reason, asOf = today.takeIf { reason == EmptyReason.NOTHING_PUBLISHED || reason == EmptyReason.NO_POLL }, attribution = attribution)

        private fun filled(candidate: ContentAddress, criterion: Criterion, lines: List<CellLine>, attribution: Attribution = Attribution.PERSON): ComparisonCell =
            if (lines.isEmpty()) empty(candidate, criterion, EmptyReason.NOTHING_PUBLISHED, attribution) else ComparisonCell(candidate, criterion, lines, attribution = attribution)

        fun cell(candidate: ContentAddress, criterion: Criterion): ComparisonCell = when (criterion.kind) {
            CriterionKind.PROGRAMME_THEME -> programme(candidate, criterion)
            // A position per sub-theme needs a format that does not exist yet: said as such, for everyone.
            CriterionKind.PROGRAMME_SUBTHEME -> empty(candidate, criterion, EmptyReason.NOT_COLLECTED_YET)
            CriterionKind.RESULT_PRESIDENTIAL_FIRST_ROUND -> results(candidate, criterion, ResultSlot.PRESIDENTIAL_FIRST_ROUND)
            CriterionKind.RESULT_PRESIDENTIAL_SECOND_ROUND -> results(candidate, criterion, ResultSlot.PRESIDENTIAL_SECOND_ROUND)
            CriterionKind.RESULT_OTHER_ELECTIONS -> results(candidate, criterion, ResultSlot.OTHER_ELECTIONS)
            CriterionKind.OWN_VOTES -> ownVotes(candidate, criterion)
            CriterionKind.OWN_VOTES_AGAINST -> ownVotes(candidate, criterion, only = BallotPosition.AGAINST)
            CriterionKind.OWN_VOTES_FOR -> ownVotes(candidate, criterion, only = BallotPosition.FOR)
            CriterionKind.OWN_VOTES_ABSTENTION -> ownVotes(candidate, criterion, only = BallotPosition.ABSTENTION)
            CriterionKind.OWN_VOTES_NOT_VOTING -> ownVotes(candidate, criterion, only = BallotPosition.NOT_VOTING)
            CriterionKind.OWN_VOTES_IN_CHAMBER -> ownVotes(candidate, criterion, chamber = criterion.key)
            CriterionKind.OWN_VOTES_OF_KIND -> ownVotes(candidate, criterion, ballotKind = criterion.key)
            CriterionKind.PARTICIPATION -> participation(candidate, criterion)
            CriterionKind.PRESENCE_AND_DELEGATIONS -> presence(candidate, criterion)
            CriterionKind.PARTY_VOTES -> partyVotes(candidate, criterion)
            CriterionKind.PROMISES -> filled(candidate, criterion, facts(candidate, FactKind.PROMISE).map(::factLine))
            CriterionKind.PROMISES_OF_STATUS -> filled(candidate, criterion, facts(candidate, FactKind.PROMISE).filter { it.promise?.tagValue == criterion.key }.map(::factLine))
            CriterionKind.PUBLIC_STATEMENTS -> statements(candidate, criterion)
            CriterionKind.CONTRADICTED_STATEMENTS -> filled(candidate, criterion, facts(candidate, FactKind.CONTRADICTED_STATEMENT).map(::factLine))
            // Only the changes the editorial team published, never deduced from two positions.
            CriterionKind.POSITION_CHANGES -> changes(candidate, criterion)
            CriterionKind.WORDS_AND_VOTES -> filled(candidate, criterion, facts(candidate, FactKind.STATEMENT_VS_VOTE).map(::factLine))
            CriterionKind.ONGOING_PROCEDURES -> cases(candidate, criterion) { it.isOngoing }
            // Only criminal convictions: a disciplinary sanction or a decision of the judge of the election is not one.
            CriterionKind.FINAL_CONVICTIONS -> cases(candidate, criterion) { it.isFinalConviction }
            CriterionKind.ACQUITTALS_AND_DISMISSALS -> cases(candidate, criterion) { it.endedWithoutConviction }
            CriterionKind.CASES_AT_STAGE -> cases(candidate, criterion) { it.tagValue == criterion.key }
            CriterionKind.CASES_IN_DOMAINS -> domains(candidate, criterion)
            CriterionKind.PUBLIC_ACCUSATIONS -> accusations(candidate, criterion)
            CriterionKind.INTERESTS_DECLARATION -> interests(candidate, criterion)
            CriterionKind.DISCIPLINARY_SANCTIONS, CriterionKind.FUNCTION_ALLOWANCES, CriterionKind.MANDATE_MEANS, CriterionKind.DECLARED_INCOME,
            CriterionKind.DIRECTORSHIPS, CriterionKind.SHAREHOLDINGS, CriterionKind.RECUSALS, CriterionKind.GIFTS, CriterionKind.DECLARED_MEETINGS,
            CriterionKind.HATVP_OPINIONS, CriterionKind.CAMPAIGN_ACCOUNTS, CriterionKind.PARTY_LOANS, CriterionKind.PARLIAMENTARY_RESERVE,
            CriterionKind.EXTRA_PARLIAMENTARY_BODIES, CriterionKind.FRIENDSHIP_GROUPS, CriterionKind.CANDIDACY_DECLARATION, CriterionKind.OFFICIAL_LIST,
            CriterionKind.ENDORSEMENTS, CriterionKind.SPONSORSHIPS, CriterionKind.CAMPAIGN_TEAM, CriterionKind.MANDATE_ALLOWANCE,
            -> pending(candidate, criterion)
            CriterionKind.PARLIAMENT_ACTIVITY -> activity(candidate, criterion)
            CriterionKind.ASSETS_DECLARATION -> pending(candidate, criterion) { AssetsRule.apply(it) }
            CriterionKind.MANAGEMENT_MANDATE -> managementMandate(candidate, criterion)
            CriterionKind.LOBBYING -> filled(candidate, criterion, facts(candidate, FactKind.LOBBYING).map(::factLine))
            CriterionKind.PUBLIC_MONEY -> filled(candidate, criterion, facts(candidate, FactKind.PUBLIC_MONEY).map(::factLine))
            CriterionKind.PARTY_ACCOUNTS -> pending(candidate, criterion, Attribution.PARTY)
            CriterionKind.PARTY_HISTORY -> memberships(candidate, criterion)
            CriterionKind.PARTY_CURRENT, CriterionKind.PARTY_ROLE, CriterionKind.PARTY_FINANCING, CriterionKind.PARTY_PUBLIC_AID, CriterionKind.PARTY_SEATS,
            CriterionKind.PARTY_EUROPEAN, CriterionKind.PARTY_PROMISES, CriterionKind.PARTY_CASES,
            -> party(candidate, criterion)
            CriterionKind.CURRENT_FUNCTION, CriterionKind.CURRENT_MANDATES, CriterionKind.PAST_MANDATES -> career(candidate, criterion)
            CriterionKind.PACTE_MEASURE -> pacte(candidate, criterion)
            CriterionKind.POLLS_FIRST_ROUND -> polls(candidate, criterion, PollSlot.FIRST_ROUND)
            CriterionKind.POLLS_SECOND_ROUND -> polls(candidate, criterion, PollSlot.SECOND_ROUND)
            CriterionKind.POLLS_OTHER_HYPOTHESES -> polls(candidate, criterion, PollSlot.OTHER)
            CriterionKind.POLLS_POPULARITY -> polls(candidate, criterion, PollSlot.BAROMETER)
        }

        /**
         * The published polls that tested the person, one line per poll and hypothesis with its mentions, most
         * recently published first. Never an average, a total, a trend nor a rank; nothing at all the day before
         * and the day of a round (the source itself hides them: this only says why the cell is empty).
         */
        private fun polls(candidate: ContentAddress, criterion: Criterion, slot: PollSlot): ComparisonCell {
            if (s.polls.masked) return empty(candidate, criterion, EmptyReason.MASKED_BEFORE_VOTE)
            val scores = s.polls.scoresOf(candidate, slot).filter { inPeriod(it.poll.fieldworkTo) }
            if (scores.isEmpty()) return empty(candidate, criterion, EmptyReason.NO_POLL)
            return ComparisonCell(
                candidate,
                criterion,
                scores.map { CellLine(text = it.poll.institute, mark = LineMark.Poll(it), detail = it.hypothesis.label, date = it.poll.publishedOn, sources = it.poll.sources, url = it.poll.noticeUrl) },
                average = s.polls.averageOf(candidate, slot),
            )
        }

        /** The position of « Décider » on the theme: its summary, the candidate's own words and their source. */
        private fun programme(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val position = grid.rows.firstOrNull { it.candidate == candidate }?.cell(criterion.key.orEmpty())?.position
                ?: return empty(candidate, criterion, EmptyReason.NOTHING_PUBLISHED)
            val line = CellLine(
                text = position.summary,
                detail = position.article.body.trim().takeIf { it.isNotEmpty() },
                quote = position.quote.text,
                date = position.quote.date,
                sources = listOf(Source(SourceKind.STATEMENT, hostOf(position.quote.url), position.quote.url, position.quote.date)),
                content = position.article.address,
                url = position.quote.url,
            )
            return ComparisonCell(candidate, criterion, listOf(line))
        }

        /** The official figures of the rounds that are over; never a round of this ballot before its last station closes. */
        private fun results(candidate: ContentAddress, criterion: Criterion, slot: ResultSlot): ComparisonCell {
            if (!s.results.published(slot)) return empty(candidate, criterion, EmptyReason.NOTHING_PUBLISHED)
            val shown = s.results.resultsOf(candidate, slot).filter { result ->
                result.date <= today && s.sheet.rounds.none { it.day == result.date && s.nowSeconds < it.freezeEnd }
            }
            if (shown.isEmpty()) return empty(candidate, criterion, EmptyReason.DID_NOT_RUN)
            return ComparisonCell(candidate, criterion, shown.map { CellLine(text = it.electionLabel, mark = LineMark.Result(it), date = it.date, sources = it.sources) })
        }

        /**
         * The person's own votes. With the official nominal data (every public ballot of the mandate, no editorial
         * choice), the four numbers of the period and the ballots; otherwise the votes « Voir » noted one by one,
         * listed without any total since they are not the whole list.
         */
        private fun ownVotes(
            candidate: ContentAddress,
            criterion: Criterion,
            /** Lists the ballots of this position only; the four numbers stay those of every ballot counted. */
            only: BallotPosition? = null,
            /** Counts the ballots of this assembly only (`an`, `senat`, `pe`). */
            chamber: String? = null,
            /** Counts the ballots of this official category only (`SPS`, `MOC`, `SPO`). */
            ballotKind: String? = null,
        ): ComparisonCell {
            val person = s.voir.person(candidate)
            val memberId = person?.let { ParliamentLinks.memberId(it.article.event) }
            val sitsAnywhere = memberId != null || person?.roles.orEmpty().any { it in PARLIAMENTARY }
            if (chamber != null) {
                val seat = memberId?.let { s.parliament?.member(it) }?.chamber?.let(ParliamentHistory::chamberCode)
                    ?: person?.roles.orEmpty().firstNotNullOfOrNull { CHAMBER_OF_ROLE[it] }
                if (seat != chamber) return empty(candidate, criterion, if (sitsAnywhere) EmptyReason.NO_MANDATE_IN_CHAMBER else EmptyReason.NO_PARLIAMENT_MANDATE)
            }
            val nominal = memberId?.let { s.parliament?.votesOf(it) }.orEmpty()
                .filter { inPeriod(CivilDate.parseIso(it.ballot.date)) && (ballotKind == null || it.ballot.kind == ballotKind) }
            if (nominal.isNotEmpty()) {
                val counts = VoteCounts(
                    inFavour = nominal.count { it.position == BallotPosition.FOR },
                    against = nominal.count { it.position == BallotPosition.AGAINST },
                    abstention = nominal.count { it.position == BallotPosition.ABSTENTION },
                    notVoting = nominal.count { it.position == BallotPosition.NOT_VOTING },
                )
                val listed = if (only != null) nominal.filter { it.position == only } else nominal
                val lines = listed.take(MAX_LINES).map { vote ->
                    CellLine(
                        text = vote.ballot.title,
                        mark = LineMark.Vote(vote.position.asVotePosition()),
                        date = CivilDate.parseIso(vote.ballot.date),
                        url = vote.ballot.url,
                    )
                }
                return ComparisonCell(candidate, criterion, lines, counts = counts, moreLines = (listed.size - lines.size).coerceAtLeast(0))
            }
            // The votes noted one by one carry no official category: they only answer the criteria by position.
            val noted = if (ballotKind != null) emptyList() else facts(candidate, FactKind.VOTE).filter { only == null || it.vote == only.asVotePosition() }
            if (noted.isNotEmpty()) return ComparisonCell(candidate, criterion, noted.map(::factLine))
            return empty(candidate, criterion, if (sitsAnywhere) EmptyReason.NOTHING_PUBLISHED else EmptyReason.NO_PARLIAMENT_MANDATE)
        }

        /**
         * The participation of the person as « Voir » defines it (D-065): the share of the public ballots of the
         * mandate, among those on the device, where the member voted, with the two raw numbers. The same
         * computation for everyone; it sorts nobody.
         */
        private fun participation(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val person = s.voir.person(candidate)
            val memberId = person?.let { ParliamentLinks.memberId(it.article.event) }
            val sits = memberId != null || person?.roles.orEmpty().any { it in PARLIAMENTARY }
            val participation = memberId?.let { id -> s.parliament?.let { MemberParticipation.of(it, id) } }
                ?: return empty(candidate, criterion, if (sits) EmptyReason.NOTHING_PUBLISHED else EmptyReason.NO_PARLIAMENT_MANDATE)
            return ComparisonCell(candidate, criterion, listOf(CellLine(text = null, mark = LineMark.ParticipationRate(participation), date = participation.figures.to)))
        }

        /** Presence and delegations over the major ballots, where the official data define them (VO-35). */
        private fun presence(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val person = s.voir.person(candidate)
            val memberId = person?.let { ParliamentLinks.memberId(it.article.event) }
            val sits = memberId != null || person?.roles.orEmpty().any { it in PARLIAMENTARY }
            val catalog = s.parliament
            if (memberId == null || catalog == null || catalog.member(memberId) == null) {
                return empty(candidate, criterion, if (sits) EmptyReason.NOTHING_PUBLISHED else EmptyReason.NO_PARLIAMENT_MANDATE)
            }
            if (!MemberPresence.covers(catalog, memberId)) return empty(candidate, criterion, EmptyReason.NOT_IN_OFFICIAL_DATA)
            val figures = MemberPresence.of(catalog, memberId) ?: return empty(candidate, criterion, EmptyReason.NOTHING_PUBLISHED)
            return ComparisonCell(candidate, criterion, listOf(CellLine(text = null, mark = LineMark.Presence(figures), date = figures.to)))
        }

        /** The public ballots where the elected members of the candidate's party voted: numbers, ballot by ballot. */
        private fun partyVotes(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            if (s.sheet.parties.none { it.concerns(candidate) }) return empty(candidate, criterion, EmptyReason.NO_PARTY_IN_HISTORY, Attribution.PARTY)
            val votes = s.partyVotes?.get(candidate) ?: return empty(candidate, criterion, EmptyReason.HISTORY_NOT_ON_DEVICE, Attribution.PARTY)
            val ballots = votes.all.filter { inPeriod(it.date) }
            if (ballots.isEmpty()) return empty(candidate, criterion, EmptyReason.NOTHING_PUBLISHED, Attribution.PARTY)
            val lines = ballots.take(MAX_LINES).map { b ->
                val d = b.distribution
                CellLine(
                    text = b.ballot.title,
                    mark = LineMark.PartyBallot(VoteCounts(d.inFavour, d.against, d.abstention, d.notVoting), b.party?.label, b.ballot.adopted),
                    date = b.date,
                    url = b.ballot.url,
                )
            }
            return ComparisonCell(candidate, criterion, lines, attribution = Attribution.PARTY, moreLines = ballots.size - lines.size)
        }

        /** The cases of the person, each with the stage of its procedure in words; never those of the party or of anyone else. */
        private fun cases(candidate: ContentAddress, criterion: Criterion, keep: (ProcedureStage) -> Boolean): ComparisonCell =
            counted(candidate, criterion, facts(candidate, FactKind.CASE).filter { fact -> fact.procedure?.let(keep) == true }.map(::factLine))

        /** Every case and every public accusation of the person in the domains of the criterion, most recent first. */
        private fun domains(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            if (!s.justice.domainsPublished) return empty(candidate, criterion, EmptyReason.NOT_COLLECTED_YET)
            val wanted = criterion.key.orEmpty().split('+').mapNotNull(JusticeDomain::fromTag).toSet()
            val cases = facts(candidate, FactKind.CASE).filter { s.justice.domainOf(it) in wanted }.map { it.date to factLine(it) }
            val alleged = publicAccusations(candidate).orEmpty().filter { it.domain in wanted }.map { it.date.latest to accusationLine(it) }
            return counted(candidate, criterion, (cases + alleged).sortedByDescending { it.first }.map { it.second })
        }

        private fun accusations(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val known = publicAccusations(candidate) ?: return empty(candidate, criterion, EmptyReason.NOT_COLLECTED_YET)
            return counted(candidate, criterion, known.map(::accusationLine))
        }

        private fun publicAccusations(candidate: ContentAddress): List<PublicAccusation>? =
            s.justice.accusationsOf(candidate)?.filter { it.person == candidate && inPeriod(it.date.latest) && !(it.article?.let { a -> ElectionFreeze.holdsBack(a, emptyList(), round) } ?: false) }

        /** An accusation: the medium and the day of its source on screen, its exact title kept in the data; never a day completed. */
        private fun accusationLine(accusation: PublicAccusation): CellLine = CellLine(
            text = null,
            mark = LineMark.Accusation(accusation),
            quote = accusation.quote,
            date = accusation.date.exactDay,
            status = accusation.status,
            sources = listOf(Source(SourceKind.INVESTIGATION, accusation.source.medium, accusation.source.url, accusation.source.publishedOn)),
            content = accusation.address,
        )

        /** A cell of justice with its numbers, counted from its lines the same way for everyone. */
        private fun counted(candidate: ContentAddress, criterion: Criterion, lines: List<CellLine>): ComparisonCell {
            if (lines.isEmpty()) return empty(candidate, criterion, EmptyReason.NOTHING_PUBLISHED)
            val stages = lines.mapNotNull { (it.mark as? LineMark.Procedure)?.stage }
            val counts = JusticeCounts(
                convictions = stages.count { it.isFinalConviction },
                ongoing = stages.count { it.isOngoing },
                accusations = lines.count { it.mark is LineMark.Accusation },
                endedWithoutConviction = stages.count { it.endedWithoutConviction },
                nonPenal = stages.count { !it.penal },
            )
            return ComparisonCell(candidate, criterion, lines, justice = counts)
        }

        /**
         * The lines of a format the ballots block is still writing, copied as they come, the most recent first; the
         * period narrows what is dated. [rule] applies the legal limits of the criterion (the declarations of assets).
         */
        private fun pending(
            candidate: ContentAddress,
            criterion: Criterion,
            attribution: Attribution = Attribution.PERSON,
            rule: (PublishedEntry) -> PublishedEntry = { it },
        ): ComparisonCell {
            val result = s.pending.entriesOf(candidate, criterion.id) ?: return empty(candidate, criterion, EmptyReason.NOT_COLLECTED_YET, attribution)
            val lines = result.entries.map(rule)
                .filter { entry ->
                    val day = entry.date ?: entry.year?.let { CivilDate(it, 12, 31) }
                    day == null || entry.state == EntryState.PUBLICATION_PLANNED || inPeriod(day)
                }
                .sortedWith(compareByDescending<PublishedEntry> { it.date ?: it.year?.let { y -> CivilDate(y, 12, 31) } })
                .map { entry -> CellLine(text = entry.text, mark = LineMark.Entry(entry), detail = entry.detail, date = entry.date, sources = entry.sources, url = entry.url) }
            // A register read for the person with no line: « Rien de déclaré au » the day it was read.
            val readOn = result.readOn
            if (lines.isEmpty() && readOn != null) {
                return ComparisonCell(candidate, criterion, empty = EmptyReason.NOTHING_DECLARED, asOf = readOn, attribution = attribution)
            }
            return filled(candidate, criterion, lines, attribution)
        }

        /** The activity in Parliament: raw numbers with their definition, for a person who sits there. */
        private fun activity(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val person = s.voir.person(candidate)
            val sits = person?.let { ParliamentLinks.memberId(it.article.event) } != null || person?.roles.orEmpty().any { it in PARLIAMENTARY }
            if (!sits) return empty(candidate, criterion, EmptyReason.NO_PARLIAMENT_MANDATE)
            return pending(candidate, criterion)
        }

        /** The fixed mention of the members of the Government (loi n° 2013-907, article 8), the same words for each of them. */
        private fun managementMandate(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val minister = s.voir.person(candidate)?.roles.orEmpty().contains(PublicRole.MINISTER)
            if (!minister) return empty(candidate, criterion, EmptyReason.ONLY_MINISTERS)
            return ComparisonCell(candidate, criterion, listOf(CellLine(text = null, mark = LineMark.ManagementMandate)))
        }

        /** The plain statements the editorial team published, most recent first, each with its date and its source. */
        private fun statements(candidate: ContentAddress, criterion: Criterion): ComparisonCell =
            filled(
                candidate,
                criterion,
                s.statements.statementsOf(candidate)
                    .filter { inPeriod(it.saidOn) && !(it.article?.let { a -> ElectionFreeze.holdsBack(a, emptyList(), round) } ?: false) }
                    .map { CellLine(text = null, quote = it.quote, detail = it.context, date = it.saidOn, sources = it.sources, content = it.address) },
            )

        /** The changes of position published, each with its two statements side by side, the later one dated. */
        private fun changes(candidate: ContentAddress, criterion: Criterion): ComparisonCell =
            filled(
                candidate,
                criterion,
                s.statements.changesOf(candidate)
                    .filter { inPeriod(it.later.saidOn) && !(it.change.article?.let { a -> ElectionFreeze.holdsBack(a, emptyList(), round) } ?: false) }
                    .map { pair -> CellLine(text = pair.subject, mark = LineMark.PositionChange(pair), date = pair.later.saidOn, sources = (pair.earlier.sources + pair.later.sources).distinct(), content = pair.change.address) },
            )

        private fun interests(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val person = s.voir.person(candidate)
            val official = person?.let { ParliamentLinks.memberId(it.article.event) }?.let { s.parliament?.member(it) }?.interestsUrl
            val link = official?.let { CellLine(text = null, mark = LineMark.OfficialLink, url = it) }
            return filled(candidate, criterion, listOfNotNull(link) + facts(candidate, FactKind.INTERESTS).map(::factLine))
        }

        /** What the sheet of the party says of the party itself: nothing here is about the person. */
        private fun party(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val party = s.voir.person(candidate)?.let(s.voir::partyOf) ?: return empty(candidate, criterion, EmptyReason.NO_PARTY, Attribution.PARTY)
            val lines = when (criterion.kind) {
                CriterionKind.PARTY_CURRENT -> listOf(
                    CellLine(text = party.name, mark = LineMark.PartyIdentity(party.acronym, party.founded), sources = party.sources, content = party.address),
                )
                CriterionKind.PARTY_ROLE ->
                    if (candidate in party.leaders) listOf(CellLine(text = party.name, mark = LineMark.PartyLeader, content = party.address)) else emptyList()
                CriterionKind.PARTY_EUROPEAN -> listOfNotNull(
                    party.europeanParty?.let { CellLine(text = it, mark = LineMark.EuropeanParty, content = party.address) },
                    party.europeanGroup?.let { CellLine(text = it, mark = LineMark.EuropeanGroup, content = party.address) },
                )
                // The facts that name the party itself, never those of its members (no guilt by association).
                CriterionKind.PARTY_PROMISES -> partyFacts(party.address, FactKind.PROMISE).map(::factLine)
                CriterionKind.PARTY_CASES -> partyFacts(party.address, FactKind.CASE).map(::factLine)
                CriterionKind.PARTY_FINANCING -> listOfNotNull(
                    party.financing?.let { financing ->
                        CellLine(
                            text = party.name,
                            mark = LineMark.Financing(financing.kind, financing.approval),
                            date = financing.date,
                            sources = listOfNotNull(financing.source),
                            content = party.address,
                        )
                    },
                )
                CriterionKind.PARTY_PUBLIC_AID -> party.publicFunding.take(1).map { aid ->
                    CellLine(text = party.name, mark = LineMark.PublicAid(aid.year, aid.amountCents), sources = listOfNotNull(aid.decree), content = party.address)
                }
                else -> party.chambers.mapNotNull { chamber ->
                    party.referenceSeats(chamber)?.let { seats ->
                        CellLine(text = party.name, mark = LineMark.Seats(chamber, seats.count), date = seats.date, sources = listOfNotNull(seats.source), content = party.address)
                    }
                }
            }
            return filled(candidate, criterion, lines, Attribution.PARTY)
        }

        private fun partyFacts(party: ContentAddress, kind: FactKind): List<Fact> =
            s.voir.factsAbout(party, kind).filter { party in it.parties && inPeriod(it.date) && !ElectionFreeze.holdsBack(it.article, it.corrections, round) }

        /** The parties the person belonged to, most recent first; said « not published yet » while no model gives them. */
        private fun memberships(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val known = s.memberships.membershipsOf(candidate) ?: return empty(candidate, criterion, EmptyReason.NOT_COLLECTED_YET, Attribution.PARTY)
            return filled(
                candidate,
                criterion,
                known.map { CellLine(text = it.partyName, mark = LineMark.Membership(it.from, it.to), date = it.from, sources = it.sources, content = it.party) },
                Attribution.PARTY,
            )
        }

        /** The function and the mandates of the sheet of « Voir », as written there; the past ones follow the period. */
        private fun career(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val person = s.voir.person(candidate) ?: return empty(candidate, criterion, EmptyReason.NOTHING_PUBLISHED)
            val lines = when (criterion.kind) {
                CriterionKind.CURRENT_FUNCTION -> listOfNotNull(person.function?.let { CellLine(text = it, sources = person.sources, content = person.address) })
                CriterionKind.CURRENT_MANDATES -> person.mandates.filter { it.current }
                    .map { CellLine(text = it.title, mark = LineMark.Mandate(it.start, it.end), detail = it.territory, date = it.start, content = person.address) }
                else -> person.mandates.filter { mandate -> !mandate.current && (mandate.end?.let { period.covers(it, today) } ?: true) }
                    .map { CellLine(text = it.title, mark = LineMark.Mandate(it.start, it.end), detail = it.territory, date = it.start, content = person.address) }
            }
            return filled(candidate, criterion, lines)
        }

        /** The answer to one measure, as the public table of « Décider » counts it (D-060, D-062). */
        private fun pacte(candidate: ContentAddress, criterion: Criterion): ComparisonCell {
            val row = board?.row(candidate) ?: return empty(candidate, criterion, EmptyReason.NOT_SENT)
            val cell = row.cells.firstOrNull { it.measure.id == criterion.key } ?: return empty(candidate, criterion, EmptyReason.NOT_SENT)
            val line = CellLine(
                text = cell.measure.title,
                mark = LineMark.Answer(cell.status),
                detail = cell.comment,
                date = row.engagement?.receivedOn,
                sources = row.engagement?.sources.orEmpty(),
                content = s.pacte?.address,
            )
            return ComparisonCell(candidate, criterion, listOf(line))
        }

        private fun factLine(fact: Fact): CellLine = CellLine(
            text = fact.title,
            mark = when (fact.kind) {
                FactKind.PROMISE -> fact.promise?.let(LineMark::Promise)
                FactKind.VOTE, FactKind.STATEMENT_VS_VOTE -> fact.vote?.let(LineMark::Vote)
                FactKind.CASE -> fact.procedure?.let { LineMark.Procedure(it, fact.sentence, fact.sentenceServed) }
                else -> null
            },
            detail = fact.article.summary,
            quote = fact.quote,
            // Never a day the source does not give: a case dated by a month or a year shows it in its title and summary.
            date = fact.date.takeIf { fact.partialDate == null },
            status = fact.status,
            sources = fact.sources,
            content = fact.address,
        )
    }

}

private val PARLIAMENTARY = setOf(PublicRole.DEPUTY, PublicRole.SENATOR, PublicRole.MEP)

/** The assembly a public role sits in, by the short code of the open data. */
private val CHAMBER_OF_ROLE = mapOf(PublicRole.DEPUTY to "an", PublicRole.SENATOR to "senat", PublicRole.MEP to "pe")

private fun BallotPosition.asVotePosition(): VotePosition = when (this) {
    BallotPosition.FOR -> VotePosition.FOR
    BallotPosition.AGAINST -> VotePosition.AGAINST
    BallotPosition.ABSTENTION -> VotePosition.ABSTENTION
    BallotPosition.NOT_VOTING -> VotePosition.NOT_VOTING
}

/** The name of the site of a web address, to name the source of a quotation. */
private fun hostOf(url: String): String = url.substringAfter("://").substringBefore('/').substringBefore('?').ifEmpty { url }

/** Which ballot the comparator opens on. */
object ComparisonScrutins {
    /** The first voting day of the ballot of [sheet], when it is known. */
    fun firstDay(sheet: ComparatorSheet): CivilDate? = sheet.rounds.firstOrNull()?.firstDay ?: sheet.election.firstRound

    /** The next ballot (the nearest first voting day from [today]); when none is to come, the most recent sheet. */
    fun default(comparators: List<ComparatorSheet>, today: CivilDate): ComparatorSheet? =
        comparators.filter { sheet -> firstDay(sheet)?.let { it >= today } == true }.minByOrNull { firstDay(it)!! } ?: comparators.firstOrNull()

    /** The ballots in the order they are offered: the nearest to come first, then the others, most recent first. */
    fun ordered(comparators: List<ComparatorSheet>, today: CivilDate): List<ComparatorSheet> {
        val (coming, others) = comparators.partition { sheet -> firstDay(sheet)?.let { it >= today } == true }
        return coming.sortedBy { firstDay(it) } + others
    }
}
