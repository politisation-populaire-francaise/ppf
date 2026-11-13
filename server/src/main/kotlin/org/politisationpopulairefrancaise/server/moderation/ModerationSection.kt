package org.politisationpopulairefrancaise.server.moderation

import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.button
import kotlinx.html.code
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.option
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.select
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.textArea
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.tr
import org.politisationpopulairefrancaise.core.contact.ReportReason
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeSection
import org.politisationpopulairefrancaise.server.backoffice.Notice
import org.politisationpopulairefrancaise.server.backoffice.Permissions
import org.politisationpopulairefrancaise.server.backoffice.SectionContext
import org.politisationpopulairefrancaise.server.backoffice.SectionRoutes
import org.politisationpopulairefrancaise.server.backoffice.dateTime
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/**
 * The section `moderation` of the back-office, « Signaler un contenu » (contract, section 9): a moderator reports a
 * content by its address (origin `team`; it joins the queue `reports`, nothing is hidden), sees the last decisions,
 * and records a transmission to PHAROS (`pharos.record`: the date and the file number only, the report itself is
 * made on the official site). Every action writes one line of the journal through the base, with identifiers and
 * codes only.
 */
class ModerationSection(private val moderation: Moderation, private val clock: Clock = Clock.systemUTC()) : BackOfficeSection {
    override val id: String = ID
    override val title: String = ModerationTexts.SECTION_TITLE
    override val permission: String = Permissions.REPORTS_DECIDE

    override fun routes(routes: SectionRoutes) {
        routes.get("") { home() }
        routes.post("") { form ->
            when (val outcome = moderation.reportByTeam(actor.accountId, form["adresse"].orEmpty(), ReportReason.fromWire(form["motif"]), form["note"])) {
                is TeamReportOutcome.Refused -> redirect(query = "erreur=${outcome.code}")
                is TeamReportOutcome.Filed -> {
                    audit("reported", outcome.itemId.toString(), details = mapOf("reason" to form["motif"].orEmpty().take(40)))
                    redirect("contenus/${outcome.itemId}", "ok=reported")
                }
            }
        }
        routes.get("contenus/{id}") {
            val reported = pathParameter("id")?.let(ReportsQueue::uuid)?.let(moderation::find) ?: return@get notFound()
            itemPage(reported)
        }
        routes.post("contenus/{id}/pharos") { form ->
            val reported = pathParameter("id")?.let(ReportsQueue::uuid)?.let(moderation::find) ?: return@post notFound()
            val back = "contenus/${reported.item.id}"
            if (!actor.has(Permissions.PHAROS_RECORD)) return@post redirect(back, "erreur=forbidden")
            val on = runCatching { LocalDate.parse(form["date"].orEmpty()) }.getOrNull()
            val reference = form["numero"].orEmpty().trim()
            if (!moderation.recordPharos(reported.item.id, on, reference, actor.accountId)) return@post redirect(back, "erreur=bad_pharos")
            audit("pharos_recorded", reported.item.id.toString(), details = mapOf("date" to on.toString(), "reference" to reference))
            redirect(back, "ok=pharos")
        }
    }

    private fun SectionContext.notice(): Notice? =
        query["erreur"]?.let(ModerationTexts.ERRORS::get)?.let { Notice(it, error = true) } ?: query["ok"]?.let(ModerationTexts.NOTICES::get)?.let { Notice(it) }

    private suspend fun SectionContext.home() {
        val recent = moderation.recentDecisions()
        val context = this
        respondPage(ModerationTexts.SECTION_TITLE, notice()) {
            h1 { +ModerationTexts.FORM_HEADING }
            p(classes = "bo-hint") { +ModerationTexts.FORM_HINT }
            form(action = context.path(), method = FormMethod.post) {
                context.csrfInput(this)
                div(classes = "bo-field") {
                    label { htmlFor = "signalement-adresse"; +ModerationTexts.FIELD_ADDRESS }
                    input(type = InputType.text, name = "adresse") {
                        id = "signalement-adresse"
                        required = true
                        maxLength = "300"
                        attributes["autocomplete"] = "off"
                        attributes["aria-describedby"] = "signalement-adresse-aide"
                    }
                    p(classes = "bo-hint") { id = "signalement-adresse-aide"; +ModerationTexts.FIELD_ADDRESS_HINT }
                }
                div(classes = "bo-field") {
                    label { htmlFor = "signalement-motif"; +ModerationTexts.FIELD_REASON }
                    select {
                        id = "signalement-motif"
                        name = "motif"
                        required = true
                        ReportReason.entries.forEach { reason -> option { value = reason.wire; +ModerationTexts.reason(reason.wire) } }
                    }
                }
                div(classes = "bo-field") {
                    label { htmlFor = "signalement-note"; +ModerationTexts.FIELD_NOTE }
                    textArea {
                        id = "signalement-note"
                        name = "note"
                        maxLength = Moderation.MAX_NOTE.toString()
                        rows = "3"
                    }
                }
                button(type = ButtonType.submit, classes = "bo-button") { +ModerationTexts.SUBMIT_REPORT }
            }
            section {
                h2 { +ModerationTexts.RECENT_HEADING }
                if (recent.isEmpty()) {
                    p(classes = "bo-hint") { +ModerationTexts.RECENT_EMPTY }
                } else {
                    table(classes = "bo-table") {
                        thead {
                            tr {
                                th { +ModerationTexts.COLUMN_CONTENT }
                                th { +ModerationTexts.COLUMN_DECISION }
                                th { +ModerationTexts.COLUMN_DATE }
                                th { +ModerationTexts.COLUMN_PHAROS }
                            }
                        }
                        tbody {
                            recent.forEach { item ->
                                tr {
                                    td { a(href = context.path("contenus/${item.id}")) { code { +item.address.take(48) } } }
                                    td { +(if (item.overturnedAt != null) ModerationTexts.OVERTURNED else item.decision?.let(ModerationTexts::decision).orEmpty()) }
                                    td { item.decidedAt?.let { dateTime(it) } }
                                    td { +(if (item.pharosOn != null) ModerationTexts.YES else ModerationTexts.NO) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun SectionContext.itemPage(reported: ReportedItem) {
        val context = this
        val today = LocalDate.now(clock.withZone(PARIS))
        respondPage(ModerationTexts.SECTION_TITLE, notice()) {
            reportedContent(moderation, reported)
            if (reported.item.open) p { a(href = Moderation.reportPath(reported.item.id)) { +ModerationTexts.OPEN_IN_QUEUE } }
            if (context.actor.has(Permissions.PHAROS_RECORD)) {
                section {
                    h2 { +ModerationTexts.PHAROS_HEADING }
                    p(classes = "bo-hint") { +ModerationTexts.PHAROS_HINT }
                    form(action = context.path("contenus/${reported.item.id}/pharos"), method = FormMethod.post) {
                        context.csrfInput(this)
                        div(classes = "bo-field") {
                            label { htmlFor = "pharos-date"; +ModerationTexts.PHAROS_DATE }
                            input(type = InputType.date, name = "date") {
                                id = "pharos-date"
                                required = true
                                max = today.toString()
                                value = (reported.item.pharosOn ?: today).toString()
                            }
                        }
                        div(classes = "bo-field") {
                            label { htmlFor = "pharos-numero"; +ModerationTexts.PHAROS_REFERENCE }
                            input(type = InputType.text, name = "numero") {
                                id = "pharos-numero"
                                required = true
                                maxLength = "60"
                                pattern = "[A-Za-z0-9 ./_\\-]{1,60}"
                                value = reported.item.pharosReference.orEmpty()
                                attributes["autocomplete"] = "off"
                            }
                        }
                        button(type = ButtonType.submit, classes = "bo-button") { +ModerationTexts.PHAROS_SUBMIT }
                    }
                }
            }
        }
    }

    companion object {
        const val ID: String = "moderation"
        private val PARIS: ZoneId = ZoneId.of("Europe/Paris")
    }
}
