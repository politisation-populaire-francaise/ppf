package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.decider.CandidateParty
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.PartyBallot
import org.politisationpopulairefrancaise.core.decider.ThemeWords
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.VotePosition
import org.politisationpopulairefrancaise.core.voir.parlement.Chamber
import org.politisationpopulairefrancaise.core.voir.parlement.MemberVote
import org.politisationpopulairefrancaise.core.voir.parlement.Participation
import org.politisationpopulairefrancaise.core.voir.parlement.PartyDistribution
import org.politisationpopulairefrancaise.core.voir.parlement.Position

/*
 * The tab « Votes publics » of the sheet of a candidate (owner's decision of 12 November 2026): « la liste de tous
 * les votes publics de ce candidat », in two lists, « Votes en tant qu'élu » and « Votes du parti ». Every public
 * ballot is listed, without any editorial choice; the filters only narrow what is read, on the device. The four
 * positions (pour, contre, abstention, non-votant) are always offered together, never « contre » alone, and a
 * party never gets a computed position: its members' votes stay four numbers (D-117).
 */

/** How far back a list goes: the same choices on the votes and on the timeline, the same for every candidate. */
enum class Lookback(val id: String, val years: Int?) {
    ONE_YEAR("1-an", 1),
    FIVE_YEARS("5-ans", 5),
    TEN_YEARS("10-ans", 10),
    ALL("tout", null),
    ;

    /** True when [date] is within the period that ends on [today] (always for [ALL]; a future date is kept). */
    fun covers(date: CivilDate, today: CivilDate): Boolean {
        val back = years ?: return true
        return date >= CivilDate(today.year - back, today.month, today.day)
    }
}

/**
 * One public vote of the person as an elected member: from the nominal votes of the parliamentary open data
 * ([member]) or, when the sheet is not linked to them, from a sourced fact of « Voir » ([fact]). [position] is one of
 * the four positions of a public ballot; null when the fact says « absent », which is not one of them.
 */
data class OwnVote(
    val id: String,
    val date: CivilDate,
    val title: String,
    val chamber: Chamber?,
    val position: Position?,
    val member: MemberVote?,
    val fact: Fact?,
)

/** What narrows a list of votes. [position] concerns the person's own votes only. */
data class VoteFilter(
    val period: Lookback = Lookback.ALL,
    val theme: String? = null,
    val chamber: Chamber? = null,
    val position: Position? = null,
    val query: String = "",
) {
    /** How many filters are set, the search aside: shown on the « Filtres » button. */
    val count: Int get() = listOf(period != Lookback.ALL, theme != null, chamber != null, position != null).count { it }
}

/** The parties of a candidate in the history of the assemblies: those of today, and each previous one with its period. */
class PartyPeriods(val current: List<CandidateParty>, val previous: List<CandidateParty>) {
    val isEmpty: Boolean get() = current.isEmpty() && previous.isEmpty()

    /** One accordion each (owner's decision of 12 November 2026): the parties of today first, then the previous ones, the latest first. */
    val all: List<CandidateParty> get() = current + previous
}

/**
 * The participation of a person in the public ballots of one mandate in one assembly, in full detail (owner's words
 * of 12 November 2026: « on affiche tout en détail […] on obtient donc sa non participation au scrutin ce qu'on
 * indique aussi »). Every number is a count of public ballots of the mandate held on the device:
 * - [total]: all of them;
 * - [voted]: those where the person voted pour, contre or abstention, [delegated] of them by delegation;
 * - [notVoted]: the others, of which [recordedNotVoting] are recorded « non-votant » with their official reason
 *   ([causes], by the code of the source) and [withoutVote] have no vote recorded (absent, or present without voting:
 *   the open data do not tell which).
 * The definition is the one of « Voir » (D-065): it measures neither the work in committee nor any other activity,
 * and nobody is ranked by it.
 */
data class MandateParticipation(
    val chamber: Chamber?,
    val total: Int,
    val voted: Int,
    val delegated: Int,
    val recordedNotVoting: Int,
    /** The official reasons of the recorded non-votes, by code, with their number; in the order of the codes. */
    val causes: List<Pair<String, Int>>,
    /** First and last day of the ballots counted. */
    val from: CivilDate?,
    val to: CivilDate?,
) {
    val notVoted: Int get() = (total - voted).coerceAtLeast(0)
    val withoutVote: Int get() = (total - voted - recordedNotVoting).coerceAtLeast(0)

    /** The share of [count] among the ballots of the mandate, rounded to the unit like the participation of « Voir ». */
    fun percent(count: Int): Int = if (total == 0) 0 else ((count * 100.0) / total + 0.5).toInt()

    companion object {
        /** From the participation « Voir » computes and the person's own recorded votes of the same mandate. */
        fun of(participation: Participation, votes: List<MemberVote>): MandateParticipation {
            val cast = votes.filter { it.position == Position.FOR || it.position == Position.AGAINST || it.position == Position.ABSTENTION }
            val notVoting = votes.filter { it.position == Position.NOT_VOTING }
            return MandateParticipation(
                chamber = votes.firstOrNull()?.entry?.chamber,
                total = participation.total,
                voted = participation.voted,
                delegated = cast.count { it.delegated },
                recordedNotVoting = notVoting.size,
                causes = notVoting.mapNotNull { it.notVotingCause }.groupingBy { it }.eachCount().toList().sortedBy { it.first },
                from = participation.from,
                to = participation.to,
            )
        }
    }
}

/**
 * How the members of a party voted in one ballot, in a word beside the four numbers (owner's decision of 12 November
 * 2026: a figure computed from public facts is allowed, with its raw numbers beside it; nothing is ranked by it).
 * The published method, the same for every party: the position that gathered the most members among pour, contre,
 * abstention and non-votants; when two positions tie for the first place the members are said « partagés ».
 */
sealed interface PartyMajority {
    data class Of(val position: Position) : PartyMajority

    /** Two positions or more tie for the first place. */
    data object Split : PartyMajority

    /** No member of the party took any of the four positions in this ballot. */
    data object NoVote : PartyMajority

    companion object {
        fun of(distribution: PartyDistribution): PartyMajority {
            val counts = listOf(
                Position.FOR to distribution.inFavour,
                Position.AGAINST to distribution.against,
                Position.ABSTENTION to distribution.abstention,
                Position.NOT_VOTING to distribution.notVoting,
            )
            val most = counts.maxOf { it.second }
            if (most <= 0) return NoVote
            val first = counts.filter { it.second == most }
            return if (first.size == 1) Of(first.single().first) else Split
        }
    }
}

object PublicVotes {
    /**
     * The person's own votes, the latest first: the nominal votes of the open data when there are some, otherwise
     * the votes written as sourced facts in « Voir ». The two are never mixed, so that no ballot is listed twice.
     */
    fun own(official: List<MemberVote>, facts: List<Fact>): List<OwnVote> {
        val votes = if (official.isNotEmpty()) {
            official.mapNotNull { vote ->
                val date = CivilDate.parseIso(vote.ballot.date) ?: return@mapNotNull null
                OwnVote(vote.ballot.id, date, vote.ballot.title, vote.entry.chamber, vote.position, vote, null)
            }
        } else {
            facts.filter { it.kind == FactKind.VOTE }.map { fact ->
                OwnVote("fait-${fact.address.identifier}", fact.date, fact.title, null, positionOf(fact.vote), null, fact)
            }
        }
        return votes.distinctBy { it.id }.sortedWith(compareByDescending<OwnVote> { it.date }.thenByDescending { it.id })
    }

    private fun positionOf(vote: VotePosition?): Position? = when (vote) {
        VotePosition.FOR -> Position.FOR
        VotePosition.AGAINST -> Position.AGAINST
        VotePosition.ABSTENTION -> Position.ABSTENTION
        VotePosition.NOT_VOTING -> Position.NOT_VOTING
        VotePosition.ABSENT, null -> null
    }

    /** [votes] narrowed by [filter]; [rules] are the published words of the themes (D-117), [today] ends the period. */
    fun filterOwn(votes: List<OwnVote>, filter: VoteFilter, rules: List<ThemeWords>, today: CivilDate): List<OwnVote> {
        val rule = filter.theme?.let { theme -> rules.firstOrNull { it.theme == theme } }
        return votes.filter { vote ->
            filter.period.covers(vote.date, today) &&
                (filter.chamber == null || vote.chamber == filter.chamber) &&
                (filter.position == null || vote.position == filter.position) &&
                (filter.theme == null || rule?.matches(vote.title) == true) &&
                (filter.query.isBlank() || FrenchText.matchesAllWords(vote.title, filter.query))
        }
    }

    /** The parties of [candidate] in the history packages, as the sheet of the comparator writes them. */
    fun partiesOf(sheet: ComparatorSheet?, candidate: ContentAddress): PartyPeriods {
        val all = sheet?.parties.orEmpty().filter { it.concerns(candidate) }
        return PartyPeriods(
            current = all.filter { it.to == null },
            previous = all.filter { it.to != null }.sortedWith(compareByDescending<CandidateParty> { it.to }.thenByDescending { it.from }.thenBy { it.party }),
        )
    }

    /**
     * The ballots of the candidate's party narrowed by [filter] (its position is not used: a party has four
     * numbers, not a position). [parties] bounds the list to the periods of membership: the parties of today, or
     * one previous party during the period the person belonged to it.
     */
    fun filterParty(ballots: List<PartyBallot>, parties: List<CandidateParty>, filter: VoteFilter, rules: List<ThemeWords>, today: CivilDate): List<PartyBallot> {
        val rule = filter.theme?.let { theme -> rules.firstOrNull { it.theme == theme } }
        return ballots.filter { ballot ->
            parties.any { it.party == ballot.distribution.party && it.covers(ballot.date) } &&
                filter.period.covers(ballot.date, today) &&
                (filter.chamber == null || ballot.chamber == filter.chamber) &&
                (filter.theme == null || rule?.matches(ballot.ballot.title) == true) &&
                (filter.query.isBlank() || FrenchText.matchesAllWords(ballot.ballot.title, filter.query))
        }
    }
}
