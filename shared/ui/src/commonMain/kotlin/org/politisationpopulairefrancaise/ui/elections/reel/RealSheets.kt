package org.politisationpopulairefrancaise.ui.elections.reel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.reel.CandidacyStatus
import org.politisationpopulairefrancaise.core.decider.reel.ConstitutionStatus
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.core.decider.reel.JusticeCase
import org.politisationpopulairefrancaise.core.decider.reel.PartySheet
import org.politisationpopulairefrancaise.core.decider.reel.PersonSheet
import org.politisationpopulairefrancaise.core.decider.reel.SourceRef
import org.politisationpopulairefrancaise.core.decider.reel.eurosText
import org.politisationpopulairefrancaise.core.decider.reel.groupedSources
import org.politisationpopulairefrancaise.core.decider.reel.numberText
import org.politisationpopulairefrancaise.core.elections.actes.ActsCatalog
import org.politisationpopulairefrancaise.ui.components.PpfInitial
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfStatusWord
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.elections.actes.verdictLabel
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The real sheet of a person and of a party, the same in « Voir » and in « Élections » (D-278). Read at a glance:
 * the essential at the top (name, role, party, dates), then short sections folded by default, each with a line
 * that says what it holds, its sources together at its end (numbered, each fact names its number). Lines of text
 * never run across a wide screen: one column of reading width on phones and tablets, two at most on wide windows.
 * A part the file does not give shows nothing; the parts every sheet has (method M17: the same sheet for everyone)
 * say in their folded line that nothing was found.
 *
 * Plain columns, no lazy list: the host scrolls (Voir puts its pages in a scrolling column).
 */

/** Test tags of the real sheets. */
object RealSheetTags {
    const val COMING = "real-sheet-coming"
    const val PERSON = "reel-sheet-person"
    const val PARTY = "reel-sheet-party"
    const val TWO_COLUMNS = "reel-sheet-two-columns"

    fun section(id: String) = "reel-section-$id"
    fun sectionToggle(id: String) = "reel-section-toggle-$id"
}

/** The width of a column of reading: about seventy characters. */
internal val READING_WIDTH = 640.dp

/** From this width the sheet puts its sections on two columns. */
internal val TWO_COLUMNS_FROM = 980.dp

/** What a sheet can open; each is optional (the party of a person, the acts of a measure). */
class RealSheetActions(
    val openPerson: (String) -> Unit = {},
    val openParty: (String) -> Unit = {},
    val openActs: ((person: String, measure: String) -> Unit)? = null,
)

// ---------------------------------------------------------------------------------------------
// Words shared by the screens of the real sheets

internal fun statusLabel(status: CandidacyStatus): StringResource = when (status) {
    CandidacyStatus.DECLARED -> Res.string.reel_status_declared
    CandidacyStatus.MENTIONED -> Res.string.reel_status_mentioned
    CandidacyStatus.WITHDRAWN -> Res.string.reel_status_withdrawn
}

private val JUSTICE_LABELS: Map<String, StringResource> = mapOf(
    "enquete-en-cours" to Res.string.reel_justice_status_enquete_en_cours,
    "mise-en-examen" to Res.string.reel_justice_status_mise_en_examen,
    "temoin-assiste" to Res.string.reel_justice_status_temoin_assiste,
    "renvoi-devant-le-tribunal" to Res.string.reel_justice_status_renvoi,
    "proces-en-cours" to Res.string.reel_justice_status_proces,
    "condamnation-en-premiere-instance" to Res.string.reel_justice_status_condamnation_premiere,
    "appel-en-cours" to Res.string.reel_justice_status_appel,
    "pourvoi-en-cassation-en-cours" to Res.string.reel_justice_status_cassation,
    "immunite-non-levee" to Res.string.reel_justice_status_immunite,
    "relaxe" to Res.string.reel_justice_status_relaxe,
    "non-lieu" to Res.string.reel_justice_status_non_lieu,
    "classement-sans-suite" to Res.string.reel_justice_status_classement,
    "condamnation-definitive" to Res.string.reel_justice_status_condamnation_definitive,
)

private val DOMAIN_LABELS: Map<String, StringResource> = mapOf(
    "probite" to Res.string.reelf_domain_probite,
    "violences" to Res.string.reelf_domain_violences,
    "vss" to Res.string.reelf_domain_vss,
    "diffamation" to Res.string.reelf_domain_diffamation,
)

/** The words of the procedure: those of the method M17, the identifier of the file when it is not one of them. */
@Composable
internal fun justiceStatus(case: JusticeCase): String = JUSTICE_LABELS[case.statusId]?.let { stringResource(it) } ?: case.statusLabel

@Composable
internal fun constitutionWords(status: ConstitutionStatus): String = when (status) {
    is ConstitutionStatus.Signed -> status.on?.let { stringResource(Res.string.reel_constitution_signed_on, it.toFrench()) } ?: stringResource(Res.string.reel_constitution_signed)
    is ConstitutionStatus.Refused -> status.on?.let { stringResource(Res.string.reel_constitution_refused_on, it.toFrench()) } ?: stringResource(Res.string.reel_constitution_refused)
    is ConstitutionStatus.NoAnswer -> stringResource(Res.string.reel_constitution_no_answer)
    ConstitutionStatus.NotContacted -> stringResource(Res.string.reel_constitution_not_contacted)
}

/** The state in a few words, for the top of a sheet; the full sentence is [constitutionWords]. */
@Composable
internal fun constitutionShort(status: ConstitutionStatus): String = when (status) {
    is ConstitutionStatus.Signed, is ConstitutionStatus.Refused -> constitutionWords(status).lowercase()
    is ConstitutionStatus.NoAnswer -> stringResource(Res.string.reelf_constitution_no_answer_short)
    ConstitutionStatus.NotContacted -> stringResource(Res.string.reelf_constitution_not_contacted_short)
}

@Composable
private fun sourceCount(count: Int): String = if (count == 1) stringResource(Res.string.reelf_source_one) else stringResource(Res.string.reelf_sources_n, count)

@Composable
internal fun RealMention(data: DeciderData, modifier: Modifier = Modifier) {
    val text = data.dataDate?.let { stringResource(Res.string.reel_mention_dated, it.toFrench()) } ?: stringResource(Res.string.reel_mention)
    Text(text, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted, modifier = modifier.testTag(RealTags.MENTION))
}

@Composable
private fun Body(text: String, modifier: Modifier = Modifier, muted: Boolean = false, strong: Boolean = false) {
    Text(
        text,
        style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
        fontWeight = if (strong) FontWeight.SemiBold else null,
        color = if (muted) PpfTheme.palette.inkMuted else PpfTheme.palette.ink,
        modifier = modifier,
    )
}

/** One fact of a section: its lines, then the number of its source in the list at the end of the section. */
@Composable
private fun Fact(title: String?, lines: List<String?>, sourceNumber: Int?, modifier: Modifier = Modifier, muted: List<String?> = emptyList()) {
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        title?.let { Body(it, strong = true) }
        lines.filterNotNull().forEach { Body(it) }
        val quiet = muted.filterNotNull() + listOfNotNull(sourceNumber?.let { stringResource(Res.string.reelf_source_number, it) })
        if (quiet.isNotEmpty()) Body(quiet.joinToString(" · "), muted = true)
    }
}

/** The numbers of the sources of a section, by address. */
internal class Footnotes(val sources: List<SourceRef>) {
    private val numbers = sources.mapIndexed { index, source -> source.url to index + 1 }.toMap()

    fun of(source: SourceRef?): Int? = source?.let { numbers[it.url] }
}

/**
 * A short section: a title and a line that says what it holds, folded by default; unfolded, its facts then its
 * sources together. Without [content] it is a plain line (nothing to unfold): « Aucune procédure relevée ».
 */
@Composable
internal fun FoldSection(
    id: String,
    title: String,
    summary: String?,
    sources: List<SourceRef> = emptyList(),
    openAtFirst: Boolean = false,
    content: (@Composable ColumnScope.(Footnotes) -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    var open by rememberSaveable(id) { mutableStateOf(openAtFirst) }
    val foldable = content != null
    val state = stringResource(if (open) Res.string.reelf_expanded else Res.string.reelf_collapsed)
    val action = stringResource(if (open) Res.string.reelf_close else Res.string.reelf_open)
    Column(Modifier.fillMaxWidth().testTag(RealSheetTags.section(id))) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .then(if (foldable) Modifier.clickable(onClickLabel = action, role = Role.Button) { open = !open }.semantics { stateDescription = state } else Modifier)
                .testTag(RealSheetTags.sectionToggle(id))
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.ink, modifier = Modifier.semantics { heading() })
                summary?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
            }
            if (foldable) Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp))
        }
        if (open && content != null) {
            val notes = Footnotes(sources)
            Column(Modifier.padding(bottom = 8.dp)) {
                content(notes)
                if (sources.isNotEmpty()) SourceList(sources)
            }
        }
        HorizontalDivider(color = palette.border)
    }
}

@Composable
private fun SourceList(sources: List<SourceRef>) {
    val open = rememberOpenUrl()
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(stringResource(Res.string.reelf_sources_count, sources.size), style = MaterialTheme.typography.labelLarge, color = PpfTheme.palette.inkMuted)
        sources.forEachIndexed { index, source ->
            val consulted = source.consultedOn?.let { ", ${it.toFrench()}" }.orEmpty()
            PpfTextLink(
                text = "${index + 1}. " + (source.publisher?.let { "$it : " }.orEmpty()) + source.title + consulted,
                onClick = { open(source.url) },
                describe = stringResource(Res.string.reel_source_named, source.title),
            )
        }
    }
}

/** One column of reading on narrow screens; two columns of reading on wide ones, [first] on the left. */
@Composable
private fun TwoColumns(first: @Composable ColumnScope.() -> Unit, second: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= TWO_COLUMNS_FROM) {
            Row(Modifier.fillMaxWidth().testTag(RealSheetTags.TWO_COLUMNS), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Column(Modifier.weight(1f).widthIn(max = READING_WIDTH), content = first)
                Column(Modifier.weight(1f).widthIn(max = READING_WIDTH), content = second)
            }
        } else {
            Column(Modifier.widthIn(max = READING_WIDTH).fillMaxWidth()) {
                first()
                second()
            }
        }
    }
}

/** The top of a sheet: the initial, the name, the line of its role, then a few quiet lines. */
@Composable
private fun SheetHead(name: String, role: String?, lines: List<String>, extra: @Composable ColumnScope.() -> Unit = {}) {
    val palette = PpfTheme.palette
    Row(Modifier.widthIn(max = READING_WIDTH).fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.Top) {
        PpfInitial(name.replace("[EXEMPLE]", "").trim(), size = 56.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
            role?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = palette.ink) }
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted) }
            extra()
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The sheet of a person

@Composable
fun RealPersonSheet(data: DeciderData, acts: ActsCatalog, person: PersonSheet, actions: RealSheetActions, modifier: Modifier = Modifier) {
    val details = person.details
    val open = rememberOpenUrl()
    val status = data.constitutionStatus(person)
    Column(modifier.fillMaxWidth().testTag(RealSheetTags.PERSON)) {
        val statusLine = stringResource(statusLabel(person.candidacy.status)) + (person.candidacy.declaredOn?.let { " · " + stringResource(Res.string.reel_declared_on, it.toFrench()).replaceFirstChar { c -> c.lowercase() } }.orEmpty())
        SheetHead(person.name, details.headline ?: person.candidacy.label, listOf(statusLine)) {
            person.party?.let { party ->
                val label = stringResource(Res.string.reelf_party_of, party.name)
                if (data.party(party.slug) != null) PpfTextLink(label, { actions.openParty(party.slug) }, Modifier.testTag(RealTags.party(party.slug)))
                else Text(label, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.ink)
            }
            details.website?.let { site -> PpfTextLink(stringResource(Res.string.reelf_website), { open(site) }) }
            Spacer(Modifier.height(6.dp))
            PpfStatusWord(stringResource(Res.string.reel_constitution) + " : " + constitutionShort(status), color = if (status is ConstitutionStatus.Signed) PpfTheme.palette.success else PpfTheme.palette.inkMuted)
            Spacer(Modifier.height(4.dp))
            RealMention(data)
        }
        HorizontalDivider(color = PpfTheme.palette.border)
        TwoColumns(
            first = {
                ProgrammeSection(data, person)
                MeasuresSection(acts, person, actions)
                ContradictedSection(person)
            },
            second = {
                CareerSection(person)
                JusticeSection(person)
                MoneySection(person)
                ResultsSection(person)
                PollsSection(person)
                PressSection(person)
                CandidacySourcesSection(person)
                // What the detailed sheet of a candidate also showed and the data of the server do not hold yet:
                // said plainly, never an empty tab (owner: what is coded stays visible).
                if (details.electionResults.isEmpty() && details.polls.isEmpty() && details.press.isEmpty()) Text(
                    stringResource(Res.string.reelf_coming),
                    style = MaterialTheme.typography.bodySmall,
                    color = PpfTheme.palette.inkMuted,
                    modifier = Modifier.padding(top = 12.dp).testTag(RealSheetTags.COMING),
                )
            },
        )
    }
}

@Composable
private fun ProgrammeSection(data: DeciderData, person: PersonSheet) {
    val measures = person.programme.measures
    // All the measures of the programme, quoted word for word, take the place of the old ten points.
    if (measures.isNotEmpty()) {
        FoldSection(
            id = "programme",
            title = stringResource(Res.string.reel_programme),
            summary = if (measures.size == 1) stringResource(Res.string.prog_sheet_one) else stringResource(Res.string.prog_sheet_many, measures.size),
            sources = emptyList(),
            content = { _ ->
                Body(stringResource(Res.string.prog_sheet_mention), muted = true)
                data.programmeThemes.themes.forEach { t ->
                    val n = measures.count { it.theme == t.id }
                    if (n > 0) Body(stringResource(Res.string.prog_sheet_theme, t.title, n))
                }
                Body(stringResource(Res.string.prog_sheet_hint), muted = true)
            },
        )
        return
    }
    val points = data.programmePoints(person)
    val summary = when (points.size) {
        0 -> person.programme.note ?: stringResource(Res.string.reel_programme_none)
        1 -> stringResource(Res.string.reelf_one_point)
        else -> stringResource(Res.string.reelf_points, points.size)
    }
    FoldSection(
        id = "programme",
        title = stringResource(Res.string.reel_programme),
        summary = summary,
        sources = groupedSources(points.map { it.source }),
        content = if (points.isEmpty()) null else { notes ->
            person.programme.note?.let { Body(it, muted = true) }
            points.forEachIndexed { index, point ->
                Fact("${index + 1}. «\u00A0${point.title}\u00A0»", listOf(point.detail, point.quote?.let { "«\u00A0$it\u00A0»" }), notes.of(point.source), muted = listOf(point.theme))
            }
        },
    )
}

@Composable
private fun MeasuresSection(acts: ActsCatalog, person: PersonSheet, actions: RealSheetActions) {
    val measures = acts.measures.filter { acts.record(person.slug, it).acts.isNotEmpty() }
    val summary = when (measures.size) {
        0 -> stringResource(Res.string.reel_measures_none)
        1 -> stringResource(Res.string.reelf_one_measure)
        else -> stringResource(Res.string.reelf_measures_count, measures.size)
    }
    FoldSection(
        id = "mesures",
        title = stringResource(Res.string.reel_measures),
        summary = summary,
        content = if (measures.isEmpty()) null else { _ ->
            measures.forEachIndexed { index, measure ->
                val verdict = verdictLabel(acts.record(person.slug, measure).verdict)
                val openActs = actions.openActs
                if (openActs != null) {
                    PpfListRow(measure.title, onClick = { openActs(person.slug, measure.id) }, detail = verdict, divider = index < measures.lastIndex, modifier = Modifier.testTag(RealTags.measure(measure.id)))
                } else {
                    Fact(measure.title, listOf(verdict), null)
                }
            }
        },
    )
}

@Composable
private fun ContradictedSection(person: PersonSheet) {
    val statements = person.contradictedStatements
    if (statements.isEmpty()) return
    FoldSection(
        id = "contredites",
        title = stringResource(Res.string.reel_contradicted),
        summary = if (statements.size == 1) stringResource(Res.string.reelf_contradicted_one) else stringResource(Res.string.reelf_contradicted_count, statements.size),
        sources = groupedSources(statements.map { it.source }),
        content = { notes ->
            statements.forEach { statement ->
                Fact(
                    statement.date?.toFrench(),
                    listOf(stringResource(Res.string.reel_statement, statement.quote), stringResource(Res.string.reel_fact, statement.fact)),
                    notes.of(statement.source),
                    muted = listOf(statement.checkedBy?.let { stringResource(Res.string.reel_checked_by, it) }),
                )
            }
        },
    )
}

@Composable
private fun CareerSection(person: PersonSheet) {
    val career = person.details.career
    if (career.isEmpty()) return
    FoldSection(
        id = "parcours",
        title = stringResource(Res.string.reelf_career),
        summary = (if (career.size == 1) stringResource(Res.string.reelf_career_one) else stringResource(Res.string.reelf_career_count, career.size)) +
            (career.count { it.current }.takeIf { it > 0 }?.let { stringResource(Res.string.reelf_career_current, it) }.orEmpty()),
        sources = groupedSources(career.map { it.source }),
        content = { notes ->
            career.forEach { step ->
                Fact(
                    listOfNotNull(step.title, step.place).joinToString(", "),
                    emptyList(),
                    notes.of(step.source),
                    muted = listOf(if (step.current) stringResource(Res.string.reelf_current) + (step.period?.let { ", $it" }.orEmpty()) else step.period),
                )
            }
        },
    )
}

@Composable
private fun JusticeSection(person: PersonSheet) {
    val cases = person.justice
    val summary = when {
        cases.isEmpty() -> stringResource(Res.string.reelf_justice_none_short)
        cases.size == 1 -> stringResource(Res.string.reelf_justice_one) + " · " + justiceStatus(cases.first())
        else -> stringResource(Res.string.reelf_justice_count, cases.size, cases.count { !it.final })
    }
    FoldSection(
        id = "justice",
        title = stringResource(Res.string.reel_justice),
        summary = summary,
        sources = groupedSources(cases.flatMap { case -> case.steps.map { it.source } }),
        content = if (cases.isEmpty() && person.justiceNote == null) null else { notes ->
            cases.forEach { case ->
                Column(Modifier.padding(vertical = 6.dp)) {
                    Body(case.title, strong = true)
                    val domain = case.domain?.let { DOMAIN_LABELS[it] }?.let { stringResource(it) }
                    Body(listOfNotNull(domain, justiceStatus(case), stringResource(if (case.final) Res.string.reel_justice_final else Res.string.reel_justice_not_final)).joinToString(" · "))
                    case.alleged?.let { Body(stringResource(Res.string.reelf_alleged, it)) }
                    if (!case.final) Body(stringResource(Res.string.reel_presumption, case.presumption ?: stringResource(Res.string.reel_justice_not_final)), muted = true)
                    case.steps.forEach { step ->
                        Fact(null, listOf(step.description), notes.of(step.source), muted = listOf(listOfNotNull(step.date?.toFrench(), step.court).joinToString(" · ").ifEmpty { null }))
                    }
                }
            }
            person.justiceNote?.let { Body(it, muted = true) }
        },
    )
}

@Composable
private fun MoneySection(person: PersonSheet) {
    val hatvp = person.details.hatvp
    val accounts = person.details.campaignAccounts
    if (hatvp.isEmpty() && accounts.isEmpty()) return
    FoldSection(
        id = "argent",
        title = stringResource(Res.string.reelf_money),
        summary = if (hatvp.size + accounts.size == 1) stringResource(Res.string.reelf_money_one) else stringResource(Res.string.reelf_money_count, hatvp.size + accounts.size),
        sources = groupedSources(hatvp.map { it.source } + accounts.map { it.source }),
        content = { notes ->
            if (hatvp.isNotEmpty()) {
                Body(stringResource(Res.string.reelf_hatvp), Modifier.padding(top = 4.dp), muted = true)
                hatvp.forEach { declaration ->
                    val dates = listOfNotNull(
                        declaration.filedOn?.let { stringResource(Res.string.reelf_hatvp_filed, it.toFrench()) },
                        declaration.publishedOn?.let { stringResource(Res.string.reelf_hatvp_published, it.toFrench()) },
                    ).joinToString(", ").ifEmpty { null }
                    Fact(declaration.kindLabel, listOf(declaration.mandate), notes.of(declaration.source), muted = listOf(dates))
                }
            }
            if (accounts.isNotEmpty()) {
                Body(stringResource(Res.string.reelf_campaign), Modifier.padding(top = 8.dp), muted = true)
                accounts.forEach { account ->
                    Fact(
                        listOfNotNull(account.election, account.year?.toString()).joinToString(", "),
                        listOf(
                            account.spentEuros?.let { stringResource(Res.string.reelf_spent, eurosText(it)) },
                            account.refundEuros?.let { stringResource(Res.string.reelf_refund, eurosText(it)) },
                            account.decisionLabel,
                        ),
                        notes.of(account.source),
                    )
                }
            }
        },
    )
}

@Composable
private fun ResultsSection(person: PersonSheet) {
    val results = person.details.electionResults
    if (results.isEmpty()) return
    FoldSection(
        id = "resultats",
        title = stringResource(Res.string.reelf_results),
        summary = if (results.size == 1) stringResource(Res.string.reelf_results_one) else stringResource(Res.string.reelf_results_count, results.size),
        sources = groupedSources(results.map { it.source }),
        content = { notes ->
            results.forEach { result ->
                Fact(
                    result.title,
                    listOf(
                        result.territory,
                        listOfNotNull(
                            result.votes?.let { stringResource(Res.string.reelf_votes, numberText(it)) },
                            result.share?.let { stringResource(Res.string.reelf_share, "$it\u00A0%") },
                        ).joinToString(", ").ifEmpty { null },
                        result.outcome,
                    ),
                    notes.of(result.source),
                    muted = listOf(result.date.toFrench()),
                )
            }
        },
    )
}

@Composable
private fun PollsSection(person: PersonSheet) {
    val polls = person.details.polls
    if (polls.isEmpty()) return
    FoldSection(
        id = "sondages",
        title = stringResource(Res.string.reelf_polls),
        summary = if (polls.size == 1) stringResource(Res.string.reelf_polls_one) else stringResource(Res.string.reelf_polls_count, polls.size),
        sources = groupedSources(polls.map { it.source }),
        content = { notes ->
            Body(stringResource(Res.string.reelf_polls_rule), muted = true)
            person.details.pollsNote?.let { Body(it, Modifier.padding(top = 4.dp), muted = true) }
            polls.forEach { poll ->
                Fact(
                    poll.institute,
                    listOf(
                        poll.sponsor?.let { stringResource(Res.string.reelf_poll_sponsor, it) },
                        stringResource(Res.string.reelf_poll_fieldwork, poll.fieldwork),
                        poll.sample?.let { stringResource(Res.string.reelf_poll_sample, numberText(it)) },
                    ),
                    notes.of(poll.source),
                    muted = listOf(poll.notice?.let { stringResource(Res.string.reelf_poll_notice, it) }),
                )
            }
        },
    )
}

@Composable
private fun PressSection(person: PersonSheet) {
    val press = person.details.press
    if (press.isEmpty()) return
    FoldSection(
        id = "presse",
        title = stringResource(Res.string.reelf_press),
        summary = if (press.size == 1) stringResource(Res.string.reelf_press_one) else stringResource(Res.string.reelf_press_count, press.size),
        sources = groupedSources(press.map { it.source }),
        content = { notes ->
            Body(stringResource(Res.string.reelf_press_rule), muted = true)
            press.forEach { article ->
                Fact(article.title, emptyList(), notes.of(article.source), muted = listOf(article.medium, article.date?.toFrench()))
            }
        },
    )
}

@Composable
private fun CandidacySourcesSection(person: PersonSheet) {
    val sources = groupedSources(person.candidacy.sources)
    if (sources.isEmpty() && person.unverified.isEmpty()) return
    FoldSection(
        id = "sources",
        title = stringResource(Res.string.reel_sources),
        summary = listOfNotNull(
            sources.size.takeIf { it > 0 }?.let { sourceCount(it) },
            person.unverified.size.takeIf { it > 0 }?.let { stringResource(Res.string.reel_unverified) + " : " + stringResource(Res.string.reelf_unverified_count, it) },
        ).joinToString(" · "),
        sources = sources,
        content = { _ ->
            person.candidacy.label?.let { Body(stringResource(Res.string.reel_label, it)) }
            if (person.unverified.isNotEmpty()) {
                Body(stringResource(Res.string.reel_unverified), Modifier.padding(top = 4.dp), strong = true)
                person.unverified.forEach { Body(it, Modifier.padding(vertical = 2.dp), muted = true) }
            }
        },
    )
}

// ---------------------------------------------------------------------------------------------
// The sheet of a party

@Composable
fun RealPartySheet(data: DeciderData, party: PartySheet, actions: RealSheetActions, modifier: Modifier = Modifier) {
    val details = party.details
    val open = rememberOpenUrl()
    Column(modifier.fillMaxWidth().testTag(RealSheetTags.PARTY)) {
        val leaders = details.currentLeaders.joinToString(", ") { "${it.name} (${it.role.replaceFirstChar { c -> c.lowercase() }})" }.ifEmpty { null }
        SheetHead(
            name = party.name + (details.acronym?.takeIf { it != party.name }?.let { " ($it)" }.orEmpty()),
            role = leaders?.let { stringResource(Res.string.reelf_led_by, it) },
            lines = listOfNotNull(details.foundedOn?.let { stringResource(Res.string.reelf_founded, it.toFrench()) }),
        ) {
            details.website?.let { site -> PpfTextLink(stringResource(Res.string.reelf_website), { open(site) }) }
            Spacer(Modifier.height(4.dp))
            RealMention(data)
        }
        details.presentation?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.ink, modifier = Modifier.widthIn(max = READING_WIDTH).padding(bottom = 12.dp))
        }
        HorizontalDivider(color = PpfTheme.palette.border)
        TwoColumns(
            first = {
                LeadersSection(data, party, actions)
                MembersSection(data, party, actions)
            },
            second = {
                ElectedSection(party)
                FinancesSection(party)
                BodiesSection(party)
                if (party.sources.isNotEmpty()) {
                    FoldSection("parti-sources", stringResource(Res.string.reel_sources), sourceCount(party.sources.size), groupedSources(party.sources), content = { _ -> })
                }
            },
        )
    }
}

@Composable
private fun LeadersSection(data: DeciderData, party: PartySheet, actions: RealSheetActions) {
    val leaders = party.details.leaders
    if (leaders.isEmpty()) return
    FoldSection(
        id = "direction",
        title = stringResource(Res.string.reelf_leaders),
        summary = party.details.currentLeaders.joinToString(", ") { it.name }.ifEmpty { null },
        sources = groupedSources(leaders.map { it.source }),
        openAtFirst = true,
        content = { notes ->
            party.details.currentLeaders.forEach { leader -> LeaderLine(data, leader.name, leader.slug, leader.role, leader.period, notes.of(leader.source), actions) }
            val former = party.details.formerLeaders
            if (former.isNotEmpty()) {
                Body(stringResource(Res.string.reelf_leaders_former), Modifier.padding(top = 8.dp), muted = true)
                former.forEach { leader -> LeaderLine(data, leader.name, leader.slug, leader.role, leader.period, notes.of(leader.source), actions) }
            }
        },
    )
}

@Composable
private fun LeaderLine(data: DeciderData, name: String, slug: String?, role: String, period: String?, source: Int?, actions: RealSheetActions) {
    val sheet = slug?.let { data.person(it) }
    if (sheet != null) {
        Column(Modifier.padding(vertical = 4.dp)) {
            PpfTextLink(name, { actions.openPerson(sheet.slug) }, Modifier.testTag(RealTags.person(sheet.slug)))
            Body(listOfNotNull(role, period, source?.let { stringResource(Res.string.reelf_source_number, it) }).joinToString(" · "), muted = true)
        }
    } else {
        Fact(name, emptyList(), source, muted = listOf(role, period))
    }
}

@Composable
private fun MembersSection(data: DeciderData, party: PartySheet, actions: RealSheetActions) {
    val members = party.members
    if (members.isEmpty()) return
    FoldSection(
        id = "membres",
        title = stringResource(Res.string.reel_members),
        summary = if (members.size == 1) stringResource(Res.string.reel_party_member) else stringResource(Res.string.reel_party_members, members.size),
        openAtFirst = party.details.leaders.isEmpty(),
        content = { _ ->
            members.forEachIndexed { index, member ->
                val detail = listOfNotNull(member.role, member.status?.let { stringResource(statusLabel(it)) }).joinToString(" · ").ifEmpty { null }
                // Only a person who has a sheet in the package is a link.
                if (data.person(member.slug) != null) {
                    PpfListRow(member.name, onClick = { actions.openPerson(member.slug) }, detail = detail, divider = index < members.lastIndex, modifier = Modifier.testTag(RealTags.person(member.slug)))
                } else {
                    Fact(member.name, emptyList(), null, muted = listOf(detail))
                }
            }
        },
    )
}

@Composable
private fun ElectedSection(party: PartySheet) {
    val elected = party.details.elected
    if (elected.isEmpty()) return
    FoldSection(
        id = "elus",
        title = stringResource(Res.string.reelf_elected),
        summary = elected.joinToString(" · ") { "${it.count} ${it.mandate.lowercase()}" },
        sources = groupedSources(elected.map { it.source }),
        content = { notes ->
            elected.forEach { line ->
                Fact("${line.count} ${line.mandate.lowercase()}", listOf(line.group), notes.of(line.source), muted = listOf(line.on?.let { stringResource(Res.string.reelf_elected_on, it.toFrench()) }))
            }
        },
    )
}

@Composable
private fun FinancesSection(party: PartySheet) {
    val finances = party.details.finances
    if (finances.isEmpty()) return
    val last = finances.first()
    FoldSection(
        id = "finances",
        title = stringResource(Res.string.reelf_finances),
        summary = listOfNotNull(stringResource(Res.string.reelf_year, last.year), last.publicFundingEuros?.let { stringResource(Res.string.reelf_public_funding, eurosText(it)) }).joinToString(" · "),
        sources = groupedSources(finances.map { it.source }),
        content = { notes ->
            finances.forEach { year ->
                Fact(
                    stringResource(Res.string.reelf_year, year.year),
                    listOf(
                        year.publicFundingEuros?.let { stringResource(Res.string.reelf_public_funding, eurosText(it)) },
                        year.incomeEuros?.let { stringResource(Res.string.reelf_income, eurosText(it)) },
                        year.spendingEuros?.let { stringResource(Res.string.reelf_spending, eurosText(it)) },
                        year.donationsEuros?.let { stringResource(Res.string.reelf_donations, eurosText(it)) },
                        year.membershipEuros?.let { stringResource(Res.string.reelf_membership, eurosText(it)) },
                    ),
                    notes.of(year.source),
                )
            }
        },
    )
}

@Composable
private fun BodiesSection(party: PartySheet) {
    val bodies = party.details.bodies
    if (bodies.isEmpty()) return
    FoldSection(
        id = "instances",
        title = stringResource(Res.string.reelf_bodies),
        summary = bodies.joinToString(", ") { it.name },
        sources = groupedSources(bodies.map { it.source }),
        content = { notes -> bodies.forEach { body -> Fact(body.name, listOf(body.role), notes.of(body.source)) } },
    )
}

// ---------------------------------------------------------------------------------------------
// The lists

/** The parties, alphabetical, with their leaders today when the file names them. */
@Composable
fun RealPartyList(data: DeciderData, onOpen: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.widthIn(max = READING_WIDTH).fillMaxWidth()) {
        data.parties.forEachIndexed { index, party ->
            val leaders = party.details.currentLeaders.joinToString(", ") { it.name }.ifEmpty { null }
            val count = party.members.size
            val members = when (count) {
                0 -> null
                1 -> stringResource(Res.string.reel_party_member)
                else -> stringResource(Res.string.reel_party_members, count)
            }
            PpfListRow(
                title = party.name + (party.details.acronym?.takeIf { it != party.name }?.let { " ($it)" }.orEmpty()),
                onClick = { onOpen(party.slug) },
                detail = listOfNotNull(leaders, members).joinToString(" · ").ifEmpty { null },
                divider = index < data.parties.lastIndex,
                modifier = Modifier.testTag(RealTags.party(party.slug)),
            )
        }
    }
}

/** The persons, in the order of the index (alphabetical), with their role and their party. */
@Composable
fun RealPersonList(data: DeciderData, onOpen: (String) -> Unit, modifier: Modifier = Modifier, persons: List<PersonSheet> = data.persons) {
    Column(modifier.widthIn(max = READING_WIDTH).fillMaxWidth()) {
        persons.forEachIndexed { index, person ->
            PpfListRow(
                title = person.name,
                onClick = { onOpen(person.slug) },
                detail = listOfNotNull(person.details.headline, person.party?.name ?: stringResource(Res.string.reel_without_party), stringResource(statusLabel(person.candidacy.status))).joinToString(" · "),
                divider = index < persons.lastIndex,
                modifier = Modifier.testTag(RealTags.person(person.slug)),
            )
        }
    }
}
