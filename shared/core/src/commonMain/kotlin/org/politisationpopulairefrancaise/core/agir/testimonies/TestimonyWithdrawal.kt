package org.politisationpopulairefrancaise.core.agir.testimonies

import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.messaging.MessagingSigner

/**
 * Withdrawal of a testimony by its witness (AG-07, « Mes témoignages »). The request is signed by a key derived from
 * the witness's own key for this envelope only: the server checks it against the key declared when the testimony was
 * sent ([TestimonySubmission.withdrawalKey]) and so knows the request comes from the witness, but neither the server
 * nor the team can tell which account it is, nor link two testimonies of the same witness.
 *
 * What a withdrawal does (docs/integration/agir-temoignages.md, section 12): a pending or refused testimony is erased
 * from the server with its encrypted files (and the original for the lawyers, D-292); a published one stops being
 * served (application, site, under its call) and its photos are erased. Copies already downloaded by others cannot be
 * taken back: the applications drop it at their next refresh, nothing more can be promised.
 */
object TestimonyWithdrawal {
    /** Path of the request: `POST /api/v1/testimonies/<id>/withdraw`, NIP-98 signed by the withdrawal key, empty body. */
    fun path(id: String): String = "/api/v1/testimonies/$id/withdraw"

    /** `GET`: the ids of the published testimonies withdrawn (public: they were published), newest first. */
    const val WITHDRAWN_PATH: String = "/api/v1/testimonies/withdrawn"

    /** The keys that may withdraw the testimony of envelope [envelopeId], or null when [account] cannot derive any. */
    fun keysFor(account: MessagingSigner, envelopeId: String): IdentityKeys? = account.derivedKeys(purpose(envelopeId))

    fun purpose(envelopeId: String): String = "ppf/testimony-withdrawal/v1/$envelopeId"
}

/** Answer of the server to a withdrawal. */
sealed interface TestimonyWithdrawResult {
    /** Withdrawn, or already gone from the server (nothing left to withdraw there). */
    data object Withdrawn : TestimonyWithdrawResult

    /** Sent before withdrawals existed (no key declared), or the key does not match: only the team can remove it. */
    data object NotWithdrawable : TestimonyWithdrawResult

    /** Not reachable: try again later; the testimony stays where it was. */
    data object Unavailable : TestimonyWithdrawResult
}
