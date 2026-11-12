package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * Where the comparator reads the parties a person belonged to over the years (owner's remark of 12 November 2026:
 * « la liste des partis qu'il a rejoins au fil de sa carrière, du plus récent au plus ancien »). The model of the
 * memberships belongs to the block of the candidate sheet; until it is delivered the comparator only knows this
 * small port, and an adapter will plug the real model into it.
 */

/** One party a person belonged to: the sheet of the party in « Voir » when it has one, its name, the dates, the sources. */
data class PartyMembership(
    val party: ContentAddress?,
    val partyName: String,
    val from: CivilDate?,
    /** Null: still a member. */
    val to: CivilDate?,
    val sources: List<Source>,
)

interface PartyMembershipsSource {
    /**
     * The memberships of [candidate], most recent first; an empty list when the person never belonged to a party;
     * null when nothing of this kind is published yet, for anyone.
     */
    fun membershipsOf(candidate: ContentAddress): List<PartyMembership>?

    companion object {
        /** No model yet: every cell says that this kind of information is not published yet. */
        val NONE: PartyMembershipsSource = object : PartyMembershipsSource {
            override fun membershipsOf(candidate: ContentAddress): List<PartyMembership>? = null
        }
    }
}
