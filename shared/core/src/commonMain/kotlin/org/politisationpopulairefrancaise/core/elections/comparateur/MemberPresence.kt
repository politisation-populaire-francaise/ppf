package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.parlement.Chamber
import org.politisationpopulairefrancaise.core.voir.parlement.Participation
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentCatalog
import org.politisationpopulairefrancaise.core.voir.parlement.Position
import org.politisationpopulairefrancaise.core.voir.parlement.PresenceAndDelegations

/**
 * « Présence et délégations » of one member (VO-35; owner's decision of 12 November 2026: « le taux de présence il
 * faut le mettre […] on ne classe rien du tout, on liste et affiche des faits »), with the very method « Voir »
 * already publishes for the groups ([PresenceAndDelegations]): over the major ballots of the member's assembly held
 * on the device since the start of the mandate, one of four outcomes per ballot, which always add up to [expected].
 * « Without vote » is absent or present without voting: the open data do not tell which. Never used to sort anyone.
 */
data class MemberPresence(
    /** The major ballots of the mandate on the device: what the four counts share. */
    val expected: Int,
    /** Voted for, against or abstained, in person. */
    val personal: Int,
    /** Voted by delegation. */
    val delegated: Int,
    /** Recorded as not voting (chairing the sitting, member of the Government…). */
    val notVoting: Int,
    /** No vote recorded. */
    val withoutVote: Int,
    val from: CivilDate?,
    val to: CivilDate?,
) {
    companion object {
        /** True when the open data of the member's assembly define major ballots at all. */
        fun covers(catalog: ParliamentCatalog, memberId: String): Boolean = catalog.member(memberId)?.chamber in PresenceAndDelegations.CHAMBERS

        /** The presence of [memberId]; null when the assembly is not covered or no major ballot of the mandate is on the device. */
        fun of(catalog: ParliamentCatalog, memberId: String): MemberPresence? {
            val member = catalog.member(memberId) ?: return null
            if (member.chamber !in PresenceAndDelegations.CHAMBERS) return null
            val since = member.since
            val ballots = catalog.ballots(member.chamber).filter { PresenceAndDelegations.isMajor(it) && (since == null || it.ballot.date >= since) }
            if (ballots.isEmpty()) return null
            var personal = 0
            var delegated = 0
            var notVoting = 0
            var withoutVote = 0
            ballots.forEach { entry ->
                val positions = entry.ballot.positions
                when (positions.of(memberId)) {
                    Position.FOR, Position.AGAINST, Position.ABSTENTION -> if (memberId in positions.delegated) delegated++ else personal++
                    Position.NOT_VOTING -> notVoting++
                    null -> withoutVote++
                }
            }
            val dates = ballots.mapNotNull { CivilDate.parseIso(it.ballot.date) }
            return MemberPresence(ballots.size, personal, delegated, notVoting, withoutVote, dates.minOrNull(), dates.maxOrNull())
        }
    }
}

/**
 * The participation of one member in the public ballots, in full (owner's words of 12 November 2026: « on affiche
 * tout en détail […] ; on obtient donc sa non participation au scrutin ce qu'on indique aussi »): for the assembly
 * and the mandate, the total of the public ballots held on the device, those where the member voted ([figures], the
 * definition of « Voir », D-065), those where the member did not, with what the source records of them (recorded as
 * not voting, with the official reason when it is given; no vote recorded) and the votes cast by delegation.
 * Facts listed for everyone alike: nothing here ranks or sorts anyone.
 */
data class MemberParticipation(
    val chamber: Chamber,
    /** Start of the mandate, as the source writes it (AAAA-MM-JJ). */
    val since: String?,
    /** Voted (for, against, abstention) and total, with the first and last day counted. */
    val figures: Participation,
    /** Recorded as not voting by the source. */
    val notVoting: Int,
    /** No vote recorded at all: absent, or present without voting; the open data do not tell which. */
    val withoutVote: Int,
    /** Among the votes cast, those cast by delegation, when the source says so. */
    val delegated: Int,
    /** The official reasons of the non-votes, by the code of the source (`PAN`, `PSE`, `MG`), with their number. */
    val causes: Map<String, Int>,
) {
    /** Did not vote: everything that is not a vote for, against or an abstention. */
    val notVoted: Int get() = figures.total - figures.voted

    val notVotedPercent: Int get() = if (figures.total == 0) 0 else 100 - figures.percent

    companion object {
        fun of(catalog: ParliamentCatalog, memberId: String): MemberParticipation? {
            val member = catalog.member(memberId) ?: return null
            val figures = catalog.participation(memberId) ?: return null
            val votes = catalog.votesOf(memberId)
            return MemberParticipation(
                chamber = member.chamber,
                since = member.since,
                figures = figures,
                notVoting = votes.count { it.position == Position.NOT_VOTING },
                withoutVote = (figures.total - votes.size).coerceAtLeast(0),
                delegated = votes.count { it.delegated },
                causes = votes.mapNotNull { it.notVotingCause }.groupingBy { it }.eachCount(),
            )
        }
    }
}
