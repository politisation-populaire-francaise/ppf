package org.politisationpopulairefrancaise.server.moderation

import kotlinx.html.FlowContent
import kotlinx.html.code
import kotlinx.html.dd
import kotlinx.html.div
import kotlinx.html.dl
import kotlinx.html.dt
import kotlinx.html.h1
import kotlinx.html.p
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
import java.time.LocalDate
import java.time.ZoneId

/**
 * The queue `appeals` (contract of the back-office, section 9): the claims of M30 against a moderation decision
 * (motive `moderation_decision`), examined by another member than the one who decided (PPF's rule, stricter than
 * DSA, article 20).
 *
 * The text of a claim is encrypted for the inbox of the team: the server cannot know which decision it contests. A
 * member who read it designates the decision (`link`), then the decision is confirmed (`uphold`) or cancelled
 * (`overturn`, which serves the content again). The author of the decision can do none of the three. The case
 * itself stays in « Échanges » for the answer to the person and its closing.
 */
class AppealsQueue(private val moderation: Moderation) : BackOfficeQueue {
    override val id: String = Moderation.APPEALS_QUEUE
    override val title: String = ModerationTexts.APPEALS_TITLE
    override val viewPermission: String = Permissions.APPEALS_DECIDE

    override fun pendingCount(): Int = moderation.pendingAppeals().size

    override fun page(cursor: String?, limit: Int): QueuePage {
        val offset = cursor?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val pending = moderation.pendingAppeals()
        val items = pending.drop(offset).take(limit).map { appeal ->
            QueueItem(
                id = appeal.caseNumber,
                title = "${ModerationTexts.APPEAL_TITLE_PREFIX} ${appeal.caseNumber}",
                receivedAt = appeal.receivedAt.epochSecond,
                deadline = appeal.deadlineAt?.epochSecond,
                level = 4,
                summary = if (appeal.itemId == null) ModerationTexts.APPEAL_UNLINKED else null,
            )
        }
        return QueuePage(items, (offset + limit).takeIf { it < pending.size }?.toString())
    }

    override fun render(itemId: String, html: FlowContent) {
        val appeal = moderation.pendingAppeal(itemId)
        if (appeal == null) {
            html.h1 { +ModerationTexts.APPEAL_GONE }
            return
        }
        html.h1 { +"${ModerationTexts.APPEAL_TITLE_PREFIX} ${appeal.caseNumber}" }
        html.div(classes = "bo-notice") {
            attributes["role"] = "status"
            +ModerationTexts.APPEAL_RULE
        }
        val contested = appeal.itemId?.let(moderation::item)
        html.dl(classes = "bo-facts") {
            dt { +ModerationTexts.FACT_CASE }
            dd { code { +appeal.caseNumber } }
            dt { +BackOfficeTexts.RECEIVED }
            dd { dateTime(appeal.receivedAt) }
            appeal.deadlineAt?.let { deadline ->
                dt { +BackOfficeTexts.DEADLINE }
                dd { dateTime(deadline) }
            }
            dt { +ModerationTexts.FACT_CONTESTED }
            dd { +(contested?.let(::decisionLabel) ?: ModerationTexts.NOT_LINKED) }
            if (contested != null) {
                contested.reason?.let { reason ->
                    dt { +BackOfficeTexts.REASON_LABEL }
                    dd { +reason }
                }
                dt { +ModerationTexts.FACT_ADDRESS }
                dd { code { +contested.address } }
            }
        }
        html.p(classes = "bo-hint") { +ModerationTexts.APPEAL_ENCRYPTED }
    }

    override fun actions(itemId: String): List<QueueAction> {
        val appeal = moderation.pendingAppeal(itemId) ?: return emptyList()
        val contestable = moderation.contestable()
        val link = contestable.takeIf { it.isNotEmpty() }?.let { decisions ->
            QueueAction(
                LINK, ModerationTexts.ACTION_LINK, viewPermission,
                choice = QueueChoice.OneOf(ModerationTexts.LINK_CHOICE, decisions.map { QueueOption(it.id.toString(), decisionLabel(it).take(QueueChoice.MAX_LENGTH)) }),
            )
        }
        if (appeal.itemId == null) return listOfNotNull(link)
        return listOfNotNull(
            QueueAction(UPHOLD, ModerationTexts.ACTION_UPHOLD, viewPermission, reasonRequired = true),
            QueueAction(OVERTURN, ModerationTexts.ACTION_OVERTURN, viewPermission, reasonRequired = true, sensitive = true),
            link,
        )
    }

    override fun perform(itemId: String, action: String, reason: String?, actor: TeamActor): ActionOutcome = perform(itemId, action, reason, null, actor)

    override fun perform(itemId: String, action: String, reason: String?, choice: String?, actor: TeamActor): ActionOutcome {
        val text = reason?.trim().orEmpty()
        val result = when (action) {
            LINK -> {
                val decision = choice?.let(ReportsQueue::uuid) ?: return ActionOutcome.Refused(BackOfficeTexts.error("choice_required"))
                moderation.linkAppeal(itemId, decision, actor.accountId)
            }
            UPHOLD, OVERTURN -> {
                if (text.isEmpty()) return ActionOutcome.Refused(BackOfficeTexts.error("reason_required"))
                moderation.decideAppeal(itemId, overturn = action == OVERTURN, reason = text, actor = actor.accountId)
            }
            else -> return ActionOutcome.Refused(BackOfficeTexts.error("unknown_action"))
        }
        return when (result) {
            AppealResult.Done -> ActionOutcome.Done
            AppealResult.NotFound -> ActionOutcome.NotFound
            AppealResult.NotLinked -> ActionOutcome.Refused(ModerationTexts.LINK_FIRST)
            AppealResult.UnknownDecision -> ActionOutcome.Refused(ModerationTexts.UNKNOWN_DECISION)
            AppealResult.OwnDecision -> ActionOutcome.Refused(ModerationTexts.OWN_DECISION)
        }
    }

    /** One decision in a few words: its date, what was decided, why, and the start of the address of the content. */
    private fun decisionLabel(item: ModerationItem): String = listOfNotNull(
        item.decidedAt?.let { LocalDate.ofInstant(it, PARIS).toString() },
        item.decision?.let(ModerationTexts::decision),
        CharterMotive.of(item.motive)?.label,
        item.address.take(40),
    ).joinToString(" · ")

    companion object {
        const val LINK: String = "link"
        const val UPHOLD: String = "uphold"
        const val OVERTURN: String = "overturn"
        private val PARIS: ZoneId = ZoneId.of("Europe/Paris")
    }
}
