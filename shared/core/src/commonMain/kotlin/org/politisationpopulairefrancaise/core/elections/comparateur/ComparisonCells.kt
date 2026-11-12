package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.decider.CellStatus
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.core.elections.paroles.PositionChangePair
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Chamber
import org.politisationpopulairefrancaise.core.voir.FactStatus
import org.politisationpopulairefrancaise.core.voir.FinancingKind
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.PromiseStatus
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VotePosition

/**
 * Why a cell is empty, always said in words at the same place for everyone: an empty cell is never filled in,
 * never hidden (docs/integration/elections.md, section 1).
 */
enum class EmptyReason {
    /** Nothing published on this criterion at the date of the cell (« rien de publié au … »). */
    NOTHING_PUBLISHED,

    /** The person sits in no assembly today: no vote in their own name (« pas de mandat parlementaire »). */
    NO_PARLIAMENT_MANDATE,

    /** The sheet of the person names no party. */
    NO_PARTY,

    /** No party of the history of the ballots is tied to this candidacy. */
    NO_PARTY_IN_HISTORY,

    /** The history of the ballots is not on this device (it is downloaded whole, by a gesture of the person). */
    HISTORY_NOT_ON_DEVICE,

    /** The official results of this election are published, and this person did not run. */
    DID_NOT_RUN,

    /** PPF publishes nothing of this kind yet, for anyone (changes of position). */
    NOT_COLLECTED_YET,

    /** The Constitution Citoyenne et Démocratique was not sent to this candidate. */
    NOT_SENT,

    /** The person sits in another assembly than the one of the criterion. */
    NO_MANDATE_IN_CHAMBER,

    /** The official data of the person's assembly do not give this. */
    NOT_IN_OFFICIAL_DATA,

    /** PPF does not show it yet, for anyone, while the owner has not decided (the professional activity of a spouse). */
    AWAITING_DECISION,

    /** Concerns the members of the Government only. */
    ONLY_MINISTERS,

    /** A register read for this person on the day of [ComparisonCell.asOf], with no line: « Rien de déclaré au … ». */
    NOTHING_DECLARED,

    /** No published poll mentions this person at the date of the cell. */
    NO_POLL,

    /** The day before and the day of a round: no poll is shown (loi n° 77-808, article 11). */
    MASKED_BEFORE_VOTE,
}

/**
 * The four positions of a public ballot, always given together: « contre » alone would be an editorial reading
 * (cahier fonctionnel, M17; D-117).
 */
data class VoteCounts(val inFavour: Int, val against: Int, val abstention: Int, val notVoting: Int) {
    val total: Int get() = inFavour + against + abstention + notVoting

    /**
     * The most numerous of the four positions; null when nobody voted or when two positions tie for first
     * (« partagés »). A figure computed from public facts (owner's decision of 12 November 2026): always shown
     * beside the four numbers it comes from, with this method, the same for every party. Never used to sort.
     */
    val mostNumerous: VotePosition?
        get() {
            val all = listOf(VotePosition.FOR to inFavour, VotePosition.AGAINST to against, VotePosition.ABSTENTION to abstention, VotePosition.NOT_VOTING to notVoting)
            val top = all.maxOf { it.second }
            if (top == 0) return null
            return all.filter { it.second == top }.singleOrNull()?.first
        }

    operator fun plus(other: VoteCounts): VoteCounts =
        VoteCounts(inFavour + other.inFavour, against + other.against, abstention + other.abstention, notVoting + other.notVoting)

    companion object {
        val ZERO: VoteCounts = VoteCounts(0, 0, 0, 0)
    }
}

/** What a line of a cell carries beside its words, shown by the interface with the same labels as « Voir ». */
sealed interface LineMark {
    /** What became of a promise: tenue, en cours, abandonnée, contraire. */
    data class Promise(val status: PromiseStatus) : LineMark

    /** How the person voted in one ballot. */
    data class Vote(val position: VotePosition) : LineMark

    /** Where a procedure stands, with the sentence pronounced and the one served when there is one. */
    data class Procedure(val stage: ProcedureStage, val sentence: String?, val sentenceServed: String?) : LineMark

    /** How the elected members of a party voted in one ballot: numbers only, never a position of the party. */
    data class PartyBallot(val counts: VoteCounts, val party: String?, val adopted: Boolean?) : LineMark

    /** The official result of one round. */
    data class Result(val result: CandidateResult) : LineMark

    /** The answer to one measure of the Constitution Citoyenne et Démocratique. */
    data class Answer(val status: CellStatus) : LineMark

    data class Financing(val kind: FinancingKind, val approval: String?) : LineMark

    data class PublicAid(val year: Int, val amountCents: Long) : LineMark

    data class Seats(val chamber: Chamber, val count: Int) : LineMark

    /** The party itself: its short name and the day it was founded. */
    data class PartyIdentity(val acronym: String?, val founded: CivilDate?) : LineMark

    /** The person leads the party, as the sheet of the party says. */
    data object PartyLeader : LineMark

    /** One party the person belonged to, with the dates when they are known. */
    data class Membership(val from: CivilDate?, val to: CivilDate?) : LineMark

    /** The European party of the national party. */
    data object EuropeanParty : LineMark

    /** The group of the party in the European Parliament. */
    data object EuropeanGroup : LineMark

    /** One mandate or function, with its dates. */
    data class Mandate(val start: CivilDate?, val end: CivilDate?) : LineMark

    /** The share of the public ballots where the person voted, with the raw numbers it comes from. */
    data class ParticipationRate(val participation: MemberParticipation) : LineMark

    /** In person, by delegation, not voting, without vote, over the major ballots. */
    data class Presence(val figures: MemberPresence) : LineMark

    /** A link to an official page (declaration of interests on the site of the HATVP). */
    data object OfficialLink : LineMark

    /** A public accusation: always « allégué », attributed, with the answer of the person and what became of it. */
    data class Accusation(val accusation: PublicAccusation) : LineMark

    /** A line of a format of the ballots block, copied from its source, with its state in words. */
    data class Entry(val entry: PublishedEntry) : LineMark

    /** The fixed mention of the members of the Government: their financial instruments are managed without any say of theirs. */
    data object ManagementMandate : LineMark

    /** A change of position: the earlier and the later statement, side by side, without comment. */
    data class PositionChange(val pair: PositionChangePair) : LineMark

    /** What one hypothesis of one published poll says of the person, with the poll and its legal mentions. */
    data class Poll(val score: PollCandidateScore) : LineMark
}

/**
 * One line of a cell: the words of the content ([text], never rewritten here), what it carries ([mark]), its
 * status (established, alleged, under investigation), its date, its sources and where to read the whole content
 * (and ask for a right of reply): [content].
 */
data class CellLine(
    val text: String?,
    val mark: LineMark? = null,
    val detail: String? = null,
    /** The exact words of the person, when the content quotes them. */
    val quote: String? = null,
    val date: CivilDate? = null,
    val status: FactStatus? = null,
    val sources: List<Source> = emptyList(),
    val content: ContentAddress? = null,
    val url: String? = null,
) {
    /** The person is presumed innocent on this line: said in words next to it, for everyone alike. */
    val presumedInnocent: Boolean get() = (mark as? LineMark.Procedure)?.stage?.presumedInnocent == true || mark is LineMark.Accusation
}

/** Whose acts a cell shows: the votes of the elected members of a party are never those of the person. */
enum class Attribution { PERSON, PARTY }

/**
 * One cell of the comparison: one candidate, one criterion. Either it has something ([lines], and for the votes
 * the four numbers of [counts]), or it is empty and says why ([empty], with [asOf] for « rien de publié au … »).
 */
data class ComparisonCell(
    val candidate: ContentAddress,
    val criterion: Criterion,
    val lines: List<CellLine> = emptyList(),
    val empty: EmptyReason? = null,
    val asOf: CivilDate? = null,
    /** The person's own votes over the period, the four numbers together; null outside the official nominal data. */
    val counts: VoteCounts? = null,
    val attribution: Attribution = Attribution.PERSON,
    /** Lines left out of [lines] because the list is long (official ballots only): the interface says so. */
    val moreLines: Int = 0,
    /** Popularity only: the average computed by the ballots block, shown apart under its own words; null when there is none. */
    val average: PollAverage? = null,
    /** Justice only: the numbers of the cell, counted the same way for everyone (section 10.6). */
    val justice: JusticeCounts? = null,
) {
    init {
        require((empty != null) == (lines.isEmpty() && counts == null)) { "A cell is empty with its reason, or filled: never both" }
        // Words and acts, polls: a list, each line on its own, and nothing that adds them up.
        require(!criterion.family.neverCounted || (counts == null && moreLines == 0)) { "No total nor counter on ${criterion.family.id}" }
    }

    val isEmpty: Boolean get() = empty != null

    /** Every source of the cell, once each, in the order of the lines. */
    val sources: List<Source> get() = lines.flatMap { it.sources }.distinct()

    /**
     * What « Seulement les différences » compares: the official figures of the cell, nothing else. Null for the
     * families where a difference would be a judgement; such a line is then always shown.
     */
    val comparable: String?
        get() {
            if (!criterion.family.officialFigures) return null
            empty?.let { return "vide:${it.name}" }
            return when (criterion.kind) {
                CriterionKind.OWN_VOTES, CriterionKind.OWN_VOTES_AGAINST, CriterionKind.OWN_VOTES_FOR, CriterionKind.OWN_VOTES_ABSTENTION,
                CriterionKind.OWN_VOTES_NOT_VOTING, CriterionKind.OWN_VOTES_IN_CHAMBER, CriterionKind.OWN_VOTES_OF_KIND,
                ->
                    counts?.let { "${it.inFavour}/${it.against}/${it.abstention}/${it.notVoting}" }
                // The official amounts and numbers of the pending formats, line by line.
                CriterionKind.MANDATE_ALLOWANCE, CriterionKind.FUNCTION_ALLOWANCES, CriterionKind.MANDATE_MEANS, CriterionKind.DECLARED_INCOME,
                CriterionKind.CAMPAIGN_ACCOUNTS, CriterionKind.PARLIAMENTARY_RESERVE, CriterionKind.PARLIAMENT_ACTIVITY, CriterionKind.SPONSORSHIPS,
                -> lines.mapNotNull { it.mark as? LineMark.Entry }.joinToString("|") { "${it.entry.text}:${it.entry.amountCents ?: it.entry.value}" }
                CriterionKind.PARTICIPATION -> lines.mapNotNull { (it.mark as? LineMark.ParticipationRate)?.participation?.figures }.joinToString("|") { "${it.voted}/${it.total}" }
                CriterionKind.PRESENCE_AND_DELEGATIONS ->
                    lines.mapNotNull { (it.mark as? LineMark.Presence)?.figures }.joinToString("|") { "${it.personal}/${it.delegated}/${it.notVoting}/${it.withoutVote}" }
                CriterionKind.RESULT_PRESIDENTIAL_FIRST_ROUND, CriterionKind.RESULT_PRESIDENTIAL_SECOND_ROUND, CriterionKind.RESULT_OTHER_ELECTIONS ->
                    lines.mapNotNull { (it.mark as? LineMark.Result)?.result }.joinToString("|") { "${it.electionId}:${it.round}:${it.votes}:${it.shareOfExpressed}" }
                else -> null
            }
        }
}
