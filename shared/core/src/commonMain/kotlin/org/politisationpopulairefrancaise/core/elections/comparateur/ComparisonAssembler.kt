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
) {
    val today: CivilDate get() = CivilDate.fromEpochSeconds(nowSeconds)

    /** The round whose freeze holds now (from 0 h the day before the first voting day to the closing), if any. */
    val frozenRound: ElectionRound? get() = sheet.frozenRound(nowSeconds)

    /** The Constitution Citoyenne et Démocratique sent for this ballot, when there is one. */
    val pacte: Pacte? get() = decider.pactes.firstOrNull { it.election.id == sheet.election.id && it.status != PacteStatus.PROPOSED }

    val tree: CriteriaTree by lazy { CriteriaTree.of(sheet, pacte) }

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
            val rows = node.criteria.filter { it.id in selection.criteria }.map { criterion ->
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
            CriterionKind.RESULT_PRESIDENTIAL_FIRST_ROUND -> results(candidate, criterion, ResultSlot.PRESIDENTIAL_FIRST_ROUND)
            CriterionKind.RESULT_PRESIDENTIAL_SECOND_ROUND -> results(candidate, criterion, ResultSlot.PRESIDENTIAL_SECOND_ROUND)
            CriterionKind.RESULT_OTHER_ELECTIONS -> results(candidate, criterion, ResultSlot.OTHER_ELECTIONS)
            CriterionKind.OWN_VOTES -> ownVotes(candidate, criterion, againstOnly = false)
            CriterionKind.OWN_VOTES_AGAINST -> ownVotes(candidate, criterion, againstOnly = true)
            CriterionKind.PARTY_VOTES -> partyVotes(candidate, criterion)
            CriterionKind.PROMISES -> filled(candidate, criterion, facts(candidate, FactKind.PROMISE).map(::factLine))
            CriterionKind.CONTRADICTED_STATEMENTS -> filled(candidate, criterion, facts(candidate, FactKind.CONTRADICTED_STATEMENT).map(::factLine))
            // No content of this kind exists yet: said as such for everyone, never deduced from two positions.
            CriterionKind.POSITION_CHANGES -> empty(candidate, criterion, EmptyReason.NOT_COLLECTED_YET)
            CriterionKind.WORDS_AND_VOTES -> filled(candidate, criterion, facts(candidate, FactKind.STATEMENT_VS_VOTE).map(::factLine))
            CriterionKind.ONGOING_PROCEDURES -> cases(candidate, criterion) { !it.endedWithoutConviction && it.presumedInnocent }
            CriterionKind.FINAL_CONVICTIONS -> cases(candidate, criterion) { !it.presumedInnocent }
            CriterionKind.ACQUITTALS_AND_DISMISSALS -> cases(candidate, criterion) { it.endedWithoutConviction }
            CriterionKind.INTERESTS_DECLARATION -> interests(candidate, criterion)
            CriterionKind.PARTY_FINANCING, CriterionKind.PARTY_PUBLIC_AID, CriterionKind.PARTY_SEATS -> party(candidate, criterion)
            CriterionKind.PACTE_MEASURE -> pacte(candidate, criterion)
            CriterionKind.POLLS_FIRST_ROUND -> polls(candidate, criterion, PollSlot.FIRST_ROUND)
            CriterionKind.POLLS_SECOND_ROUND -> polls(candidate, criterion, PollSlot.SECOND_ROUND)
            CriterionKind.POLLS_OTHER_HYPOTHESES -> polls(candidate, criterion, PollSlot.OTHER)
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
        private fun ownVotes(candidate: ContentAddress, criterion: Criterion, againstOnly: Boolean): ComparisonCell {
            val person = s.voir.person(candidate)
            val memberId = person?.let { ParliamentLinks.memberId(it.article.event) }
            val nominal = memberId?.let { s.parliament?.votesOf(it) }.orEmpty().filter { inPeriod(CivilDate.parseIso(it.ballot.date)) }
            if (nominal.isNotEmpty()) {
                val counts = VoteCounts(
                    inFavour = nominal.count { it.position == BallotPosition.FOR },
                    against = nominal.count { it.position == BallotPosition.AGAINST },
                    abstention = nominal.count { it.position == BallotPosition.ABSTENTION },
                    notVoting = nominal.count { it.position == BallotPosition.NOT_VOTING },
                )
                val listed = if (againstOnly) nominal.filter { it.position == BallotPosition.AGAINST } else nominal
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
            val noted = facts(candidate, FactKind.VOTE).filter { !againstOnly || it.vote == VotePosition.AGAINST }
            if (noted.isNotEmpty()) return ComparisonCell(candidate, criterion, noted.map(::factLine))
            val sits = memberId != null || person?.roles.orEmpty().any { it in PARLIAMENTARY }
            return empty(candidate, criterion, if (sits) EmptyReason.NOTHING_PUBLISHED else EmptyReason.NO_PARLIAMENT_MANDATE)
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
            filled(candidate, criterion, facts(candidate, FactKind.CASE).filter { fact -> fact.procedure?.let(keep) == true }.map(::factLine))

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
                CriterionKind.PARTY_FINANCING -> listOf(
                    CellLine(
                        text = party.name,
                        mark = LineMark.Financing(party.financing.kind, party.financing.approval),
                        date = party.financing.date,
                        sources = listOfNotNull(party.financing.source),
                        content = party.address,
                    ),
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
            date = fact.date,
            status = fact.status,
            sources = fact.sources,
            content = fact.address,
        )
    }

}

private val PARLIAMENTARY = setOf(PublicRole.DEPUTY, PublicRole.SENATOR, PublicRole.MEP)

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
