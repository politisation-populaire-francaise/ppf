package org.politisationpopulairefrancaise.server.moderation

import kotlinx.html.FlowContent
import kotlinx.html.a
import kotlinx.html.code
import kotlinx.html.dd
import kotlinx.html.div
import kotlinx.html.dl
import kotlinx.html.dt
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.li
import kotlinx.html.p
import kotlinx.html.strong
import kotlinx.html.ul
import org.politisationpopulairefrancaise.core.identity.PublicKey
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.server.backoffice.ActionOutcome
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeQueue
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeTexts
import org.politisationpopulairefrancaise.server.backoffice.Permissions
import org.politisationpopulairefrancaise.server.backoffice.QueueAction
import org.politisationpopulairefrancaise.server.backoffice.QueueChoice
import org.politisationpopulairefrancaise.server.backoffice.QueueItem
import org.politisationpopulairefrancaise.server.backoffice.QueueOption
import org.politisationpopulairefrancaise.server.backoffice.QueuePage
import org.politisationpopulairefrancaise.server.backoffice.TeamActor
import org.politisationpopulairefrancaise.server.backoffice.dateTime
import org.politisationpopulairefrancaise.server.backoffice.sectionPath
import java.util.UUID

/**
 * The queue `reports` (contract of the back-office, section 9): the reported contents waiting for a human decision,
 * the red alerts of a tool and the reports « illicite » first.
 *
 * - keep (maintenir): the content stays online; a content masked by a red alert is served again at once;
 * - hide (masquer): with a motive of the content charter, the content is not served any more;
 * - remove (retirer): the same with a mandatory text, and sensitive (the passkey is asked again after 5 minutes).
 *
 * Shown to the team: the public content in question, the pseudonymous key of its author, the counts and reason codes
 * of the reports. Never who reported. The base writes the journal (motive as the choice, text as the reason).
 */
class ReportsQueue(private val moderation: Moderation) : BackOfficeQueue {
    override val id: String = Moderation.REPORTS_QUEUE
    override val title: String = ModerationTexts.REPORTS_TITLE
    override val viewPermission: String = Permissions.REPORTS_DECIDE

    override fun pendingCount(): Int = moderation.pendingCount()

    override fun page(cursor: String?, limit: Int): QueuePage {
        val offset = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val pending = moderation.pending()
        val items = pending.drop(offset).take(limit).map(::itemOf)
        return QueuePage(items, (offset + limit).takeIf { it < pending.size }?.toString())
    }

    override fun render(itemId: String, html: FlowContent) {
        val reported = itemIdOf(itemId)?.let(moderation::find)
        if (reported == null) {
            html.h1 { +ModerationTexts.ITEM_GONE }
            return
        }
        html.reportedContent(moderation, reported)
        html.p { a(href = sectionPath(ModerationSection.ID, "contenus/${reported.item.id}")) { +ModerationTexts.MORE_LINK } }
        if (reported.item.open) html.p(classes = "bo-hint") { +ModerationTexts.DECISION_HINT }
    }

    override fun actions(itemId: String): List<QueueAction> {
        itemIdOf(itemId)?.let(moderation::find)?.takeIf { it.item.open } ?: return emptyList()
        val motives = QueueChoice.OneOf(ModerationTexts.MOTIVE_CHOICE, CharterMotive.entries.map { QueueOption(it.code, it.label) })
        return listOf(
            QueueAction(KEEP, ModerationTexts.ACTION_KEEP, viewPermission, reasonAllowed = true),
            QueueAction(HIDE, ModerationTexts.ACTION_HIDE, viewPermission, reasonAllowed = true, choice = motives),
            QueueAction(REMOVE, ModerationTexts.ACTION_REMOVE, viewPermission, reasonRequired = true, sensitive = true, choice = motives),
        )
    }

    override fun perform(itemId: String, action: String, reason: String?, actor: TeamActor): ActionOutcome = perform(itemId, action, reason, null, actor)

    override fun perform(itemId: String, action: String, reason: String?, choice: String?, actor: TeamActor): ActionOutcome {
        val id = itemIdOf(itemId) ?: return ActionOutcome.NotFound
        val decision = when (action) {
            KEEP -> ModerationDecision.KEEP
            HIDE -> ModerationDecision.HIDE
            REMOVE -> ModerationDecision.REMOVE
            else -> return ActionOutcome.Refused(BackOfficeTexts.error("unknown_action"))
        }
        val motive = CharterMotive.of(choice)
        if (decision != ModerationDecision.KEEP && motive == null) return ActionOutcome.Refused(BackOfficeTexts.error("choice_required"))
        val text = reason?.trim().orEmpty()
        // A removal, and the motive « autre », say why in words.
        if ((decision == ModerationDecision.REMOVE || (decision != ModerationDecision.KEEP && motive == CharterMotive.OTHER)) && text.isEmpty()) {
            return ActionOutcome.Refused(BackOfficeTexts.error("reason_required"))
        }
        return when (moderation.decide(id, decision, motive, text, actor.accountId)) {
            DecisionResult.Done -> ActionOutcome.Done
            DecisionResult.NotFound -> ActionOutcome.NotFound
            DecisionResult.AlreadyDecided -> ActionOutcome.AlreadyDecided
            DecisionResult.Encrypted -> ActionOutcome.Refused(ModerationTexts.ERRORS.getValue("encrypted"))
        }
    }

    private fun itemOf(reported: ReportedItem): QueueItem {
        val event = moderation.contentOf(reported.item)
        val reasons = reported.tally.reasons.keys.sorted().joinToString(", ") { ModerationTexts.reason(it).lowercase() }
        return QueueItem(
            id = reported.item.id.toString(),
            title = contentTitle(event),
            receivedAt = (reported.tally.lastAt ?: reported.item.createdAt).epochSecond,
            deadline = reported.deadline.epochSecond,
            level = reported.level,
            summary = listOfNotNull(
                ModerationTexts.reportsCount(reported.tally.user, reported.tally.team, reported.tally.ai),
                reasons.ifEmpty { null },
                reported.item.aiLevel?.let { "${ModerationTexts.AUTOMATED_SHORT}, alerte ${it.db}" },
                ModerationTexts.WITHHELD_PROVISIONAL.lowercase().takeIf { reported.item.withheld == WithheldState.PROVISIONAL },
            ).joinToString(" · "),
        )
    }

    companion object {
        const val KEEP: String = "keep"
        const val HIDE: String = "hide"
        const val REMOVE: String = "remove"

        /** The title of a content for the lists: its own title when it has one, never its text. */
        internal fun contentTitle(event: SignedEvent?): String =
            (event?.firstTagValue("title") ?: event?.firstTagValue("name"))?.take(120)?.ifBlank { null }
                ?: event?.let { "${ModerationTexts.CONTENT_UNTITLED} (type ${it.kind})" }
                ?: ModerationTexts.CONTENT_UNTITLED
    }
}

/**
 * The detail of a reported content, shared by the queue and by the section `moderation`: the state of the decision,
 * the reports (counts and reason codes), what the public sees now, and the public content itself.
 */
internal fun FlowContent.reportedContent(moderation: Moderation, reported: ReportedItem) {
    val item = reported.item
    val event = moderation.contentOf(item)
    h1 { +ReportsQueue.contentTitle(event) }
    when {
        item.overturnedAt != null -> notice(ModerationTexts.OVERTURNED)
        item.decision == ModerationDecision.KEEP -> notice(ModerationTexts.DECIDED_KEEP)
        item.decision == ModerationDecision.HIDE -> notice(ModerationTexts.DECIDED_HIDE)
        item.decision == ModerationDecision.REMOVE -> notice(ModerationTexts.DECIDED_REMOVE)
        item.aiLevel == AiLevel.ROUGE && item.withheld == WithheldState.PROVISIONAL -> notice(ModerationTexts.AI_RED, alert = true)
        item.aiLevel == AiLevel.ROUGE -> notice(ModerationTexts.AI_RED_NOT_MASKED, alert = true)
        item.aiLevel == AiLevel.ORANGE -> notice(ModerationTexts.AI_ORANGE)
    }
    dl(classes = "bo-facts") {
        dt { +ModerationTexts.FACT_REPORTS }
        dd {
            +(if (item.open) ModerationTexts.reportsCount(reported.tally.user, reported.tally.team, reported.tally.ai) else (item.reportsAtDecision ?: 0).toString())
        }
        if (reported.tally.reasons.isNotEmpty()) {
            dt { +ModerationTexts.FACT_REASONS }
            reported.tally.reasons.entries.sortedByDescending { it.value }.forEach { (code, count) -> dd { +"${ModerationTexts.reason(code)} ($count)" } }
        }
        dt { +ModerationTexts.FACT_FIRST }
        dd { dateTime(item.createdAt) }
        reported.tally.lastAt?.let { last ->
            dt { +ModerationTexts.FACT_LAST }
            dd { dateTime(last) }
        }
        if (item.open) {
            dt { +ModerationTexts.FACT_DEADLINE }
            dd { dateTime(reported.deadline) }
            dt { +ModerationTexts.FACT_LEVEL }
            dd { +"${reported.level} / 5" }
        } else {
            dt { +ModerationTexts.FACT_DECISION }
            dd { +(item.decision?.let(ModerationTexts::decision) ?: "") }
            CharterMotive.of(item.motive)?.let { motive ->
                dt { +ModerationTexts.FACT_MOTIVE }
                dd { +motive.label }
            }
            item.reason?.let { reason ->
                dt { +BackOfficeTexts.REASON_LABEL }
                dd { +reason }
            }
            item.decidedAt?.let { at ->
                dt { +ModerationTexts.FACT_DECIDED_AT }
                dd { dateTime(at) }
            }
        }
        dt { +ModerationTexts.FACT_VISIBILITY }
        dd {
            +when (item.withheld) {
                WithheldState.PROVISIONAL -> ModerationTexts.WITHHELD_PROVISIONAL
                WithheldState.HIDDEN -> ModerationTexts.WITHHELD_HIDDEN
                WithheldState.REMOVED -> ModerationTexts.WITHHELD_REMOVED
                null -> ModerationTexts.VISIBLE
            }
        }
        dt { +ModerationTexts.FACT_PHAROS }
        dd { +(item.pharosOn?.let { "$it, dossier ${item.pharosReference}" } ?: ModerationTexts.PHAROS_NONE) }
        dt { +ModerationTexts.FACT_ADDRESS }
        dd { code { +item.address } }
        if (event != null) {
            dt { +ModerationTexts.FACT_AUTHOR }
            dd { code { +(runCatching { PublicKey.fromHex(event.pubkey).npub }.getOrDefault(event.pubkey)) } }
            dt { +ModerationTexts.FACT_PUBLISHED }
            dd { dateTime(event.createdAt) }
            dt { +ModerationTexts.FACT_KIND }
            dd { +event.kind.toString() }
            val links = event.tags.filter { it.size >= 2 && it[0] in LINK_TAGS }.map { it[1] }
            if (links.isNotEmpty()) {
                dt { +ModerationTexts.FACT_LINKS }
                // Shown as text, never as links: the team checks an address before anyone follows it.
                links.take(20).forEach { link -> dd { code { +link.take(300) } } }
            }
        }
    }
    val notes = moderation.teamNotes(item.id)
    if (notes.isNotEmpty()) {
        h2 { +ModerationTexts.TEAM_NOTES }
        ul { notes.forEach { note -> li { +note } } }
    }
    h2 { +ModerationTexts.CONTENT_HEADING }
    if (event == null) {
        p(classes = "bo-hint") { +ModerationTexts.CONTENT_MISSING }
    } else {
        event.firstTagValue("summary")?.let { summary -> p { strong { +summary } } }
        event.content.lines().filter { it.isNotBlank() }.forEach { line -> p { +line } }
    }
}

/** The id of an item as the pages carry it, or null when it is not one. */
internal fun itemIdOf(value: String): UUID? = runCatching { UUID.fromString(value) }.getOrNull()

private val LINK_TAGS = setOf("r", "link", "url", "image")

private fun FlowContent.notice(text: String, alert: Boolean = false) {
    div(classes = if (alert) "bo-notice bo-notice-warning" else "bo-notice") {
        attributes["role"] = if (alert) "alert" else "status"
        +text
    }
}
