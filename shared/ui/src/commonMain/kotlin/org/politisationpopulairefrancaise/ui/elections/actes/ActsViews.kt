package org.politisationpopulairefrancaise.ui.elections.actes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.actes.ActKind
import org.politisationpopulairefrancaise.core.elections.actes.ActPosition
import org.politisationpopulairefrancaise.core.elections.actes.ActsCatalog
import org.politisationpopulairefrancaise.core.elections.actes.CandidateAct
import org.politisationpopulairefrancaise.core.elections.actes.MeasureRecord
import org.politisationpopulairefrancaise.core.elections.actes.MeasureVerdict
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.ui.components.PpfInitial
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The acts of the candidates, measure by measure (D-246): the pieces shared by the result of the comparator
 * (one card per candidate) and by the page « tous les actes » (a dated timeline). Only facts with their source:
 * no score, no ranking, no comment; the only red is the mark of a contradiction, always written in words.
 */

/** Test tags of the acts, on the result of the comparator and on the page of all the acts. */
object ActsTags {
    const val RESULT = "acts-result"
    const val PAGE = "acts-page"
    const val MEASURE_TITLE = "acts-measure-title"
    const val ALL_CRITERIA = "acts-all-criteria"
    const val BY_MEASURE = "acts-by-measure"
    const val EXAMPLE_NOTE = "acts-example-note"
    const val EMPTY = "acts-empty"
    const val COUNT = "acts-count"

    fun theme(id: String) = "acts-theme-$id"
    fun card(candidate: String) = "acts-card-$candidate"
    fun verdict(candidate: String) = "acts-verdict-$candidate"
    fun seeAll(candidate: String) = "acts-see-all-$candidate"
    fun otherMeasure(id: String) = "acts-measure-$id"
    fun act(id: String) = "acts-act-$id"
    fun contradiction(id: String) = "acts-contradiction-$id"
    fun source(id: String) = "acts-source-$id"
    fun filter(id: String) = "acts-filter-$id"
}

/** The file of the acts on the device: none is bundled (the fictional one is read by the tests only); the demonstration build adds the real one, kept out of the repository. */
internal const val ACTS_FILE: String = "files/actes/actes.json"

/** The acts on the device; null while they are being read, [ActsCatalog.EMPTY] when there is none. */
@Composable
fun rememberActsCatalog(): ActsCatalog? {
    val state = produceState<ActsCatalog?>(null) {
        value = runCatching { Res.readBytes(ACTS_FILE).decodeToString() }.getOrNull()?.let(ActsCatalog::parse) ?: ActsCatalog.EMPTY
    }
    return state.value
}

/** The four words of a verdict: never anything else, never a score. */
@Composable
internal fun verdictLabel(verdict: MeasureVerdict): String = stringResource(
    when (verdict) {
        MeasureVerdict.FOR -> Res.string.acts_verdict_for
        MeasureVerdict.AGAINST -> Res.string.acts_verdict_against
        MeasureVerdict.CONTRADICTED -> Res.string.acts_verdict_contradicted
        MeasureVerdict.NONE -> Res.string.acts_verdict_none
    },
)

@Composable
internal fun positionLabel(position: ActPosition): String = stringResource(
    when (position) {
        ActPosition.FOR -> Res.string.acts_verdict_for
        ActPosition.AGAINST -> Res.string.acts_verdict_against
        ActPosition.ABSTENTION -> Res.string.acts_position_abstention
    },
)

private fun positionIcon(position: ActPosition): ImageVector = when (position) {
    ActPosition.FOR -> Lucide.CircleCheck
    ActPosition.AGAINST -> Lucide.Ban
    ActPosition.ABSTENTION -> Lucide.Minus
}

/** The short name of an act: the one of the file when it has one, else the word of its kind. */
@Composable
internal fun kindLabel(act: CandidateAct): String = act.label ?: stringResource(
    when (act.kind) {
        ActKind.PROGRAMME -> Res.string.acts_kind_programme
        ActKind.VOTE -> Res.string.acts_kind_vote
        ActKind.SPEECH -> Res.string.acts_kind_speech
        ActKind.INTERVIEW -> Res.string.acts_kind_interview
        ActKind.OTHER -> Res.string.acts_kind_other
    },
)

/** « du 3 mars 2025 », « de mars 2025 », « de 2022 »: as precise as the source. */
@Composable
private fun ofDate(date: PartialDate): String =
    stringResource(if (date.exactDay != null) Res.string.acts_of_day else Res.string.acts_of_period, date.toFrench())

/**
 * « Contredit son vote du 3 mars 2025 »: the mark of the act that contradicts [other], written from the kind and
 * the date of that other act. Never the word « mensonge » (method M17).
 */
@Composable
internal fun contradictionLabel(other: CandidateAct): String = stringResource(
    when (other.kind) {
        ActKind.PROGRAMME -> Res.string.acts_contradicts_programme
        ActKind.VOTE -> Res.string.acts_contradicts_vote
        ActKind.SPEECH -> Res.string.acts_contradicts_speech
        ActKind.INTERVIEW -> Res.string.acts_contradicts_interview
        ActKind.OTHER -> Res.string.acts_contradicts_other
    },
    ofDate(other.date),
)

/** What a record amounts to under the name: « Constant · 4 actes depuis 2022 », « 3 actes pour, 2 contre ». */
@Composable
internal fun recordSummary(record: MeasureRecord): String? {
    val count = record.acts.size
    if (count == 0) return null
    val acts = pluralStringResource(Res.plurals.acts_count, count, count)
    return when (record.verdict) {
        MeasureVerdict.CONTRADICTED -> stringResource(
            Res.string.acts_summary_split,
            pluralStringResource(Res.plurals.acts_count_for, record.forCount, record.forCount),
            record.againstCount,
        )
        MeasureVerdict.NONE -> pluralStringResource(Res.plurals.acts_count_abstention, record.abstentionCount, record.abstentionCount)
        else -> {
            val since = record.since
            when {
                count > 1 && since != null -> stringResource(Res.string.acts_summary_constant, acts, since)
                else -> acts
            }
        }
    }
}

/** The word of a position with its sign, in ink: the colour never carries the meaning. */
@Composable
internal fun PositionWord(position: ActPosition, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(positionIcon(position), contentDescription = null, tint = palette.ink, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text(positionLabel(position), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.ink, maxLines = 1)
    }
}

/** The word of a verdict; « S'est contredit » alone is in the urgent colour, with its sign. */
@Composable
internal fun VerdictWord(verdict: MeasureVerdict, modifier: Modifier = Modifier, detail: String? = null) {
    val palette = PpfTheme.palette
    val contradicted = verdict == MeasureVerdict.CONTRADICTED
    val text = verdictLabel(verdict) + if (detail != null) stringResource(Res.string.acts_verdict_detail, detail) else ""
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (contradicted) {
            Icon(Lucide.TriangleExclamationPoint, contentDescription = null, tint = palette.accent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = when {
                contradicted -> palette.accentInk
                verdict == MeasureVerdict.NONE -> palette.inkMuted
                else -> palette.ink
            },
        )
    }
}

/** The mark of a contradiction under an act. */
@Composable
internal fun ContradictionMark(act: CandidateAct, other: CandidateAct, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Row(modifier.testTag(ActsTags.contradiction(act.id)), verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.TriangleExclamationPoint, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(contradictionLabel(other), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.accentInk)
    }
}

/** The words of an act: its quotation between French quotation marks, or its neutral description. */
@Composable
internal fun actText(act: CandidateAct): String = act.quote?.let { stringResource(Res.string.acts_quote, it) } ?: act.description.orEmpty()

/** When, or where in the source: « 3 mars 2025 », and « p. 12 » for a programme already named with its year. */
internal fun actWhen(act: CandidateAct, short: Boolean): String {
    val date = act.date.exactDay?.let { if (short) it.toFrenchShort() else it.toFrench() } ?: act.date.toFrench()
    val reference = act.reference
    return when {
        act.kind != ActKind.PROGRAMME || reference == null -> date
        act.label?.contains(act.date.year.toString()) == true -> reference
        else -> "$date, $reference"
    }
}

/** One act inside the card of a candidate: kind and date, position, text, mark of the contradiction. */
@Composable
internal fun ActLine(act: CandidateAct, record: MeasureRecord, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Column(modifier.fillMaxWidth().testTag(ActsTags.act(act.id)).semantics(mergeDescendants = true) {}) {
        HorizontalDivider(color = palette.border)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text(
                stringResource(Res.string.acts_kind_and_when, kindLabel(act), actWhen(act, short = true)),
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            PositionWord(act.position)
        }
        Spacer(Modifier.height(3.dp))
        Text(actText(act), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        record.contradicted(act)?.let { other ->
            Spacer(Modifier.height(6.dp))
            ContradictionMark(act, other)
        }
        Spacer(Modifier.height(12.dp))
    }
}

/**
 * The card of one candidate on one measure: the name, what the acts amount to in words, the most recent acts and
 * the link to all of them. Without any act: « Aucune position trouvée », said the same way for everyone.
 */
@Composable
internal fun CandidateActsCard(
    name: String,
    record: MeasureRecord,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    shown: Int = SHOWN_ACTS,
) {
    val palette = PpfTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth().testTag(ActsTags.card(record.candidate)),
        shape = RoundedCornerShape(20.dp),
        color = palette.surface0,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PpfInitial(name, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                // The verdict under the name, on its own line: a long name or a long verdict never squeezes the other.
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
                    VerdictWord(record.verdict, Modifier.testTag(ActsTags.verdict(record.candidate)))
                    recordSummary(record)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (record.acts.isEmpty()) {
                HorizontalDivider(color = palette.border)
                Text(
                    stringResource(Res.string.acts_none_detail),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    modifier = Modifier.padding(vertical = 12.dp).testTag(ActsTags.EMPTY),
                )
            } else {
                record.acts.take(shown).forEach { ActLine(it, record) }
                val count = record.acts.size
                PpfTextLink(
                    text = pluralStringResource(Res.plurals.acts_see_all, count, count),
                    onClick = onSeeAll,
                    modifier = Modifier.testTag(ActsTags.seeAll(record.candidate)),
                    describe = stringResource(Res.string.acts_see_all_of, name),
                )
            }
        }
    }
}

/** How many acts a card shows before « Voir ses N actes ». */
internal const val SHOWN_ACTS: Int = 3

/** One point of the timeline of the page of all the acts: date, kind, position, text, mark, source. */
@Composable
internal fun ActTimelineItem(act: CandidateAct, record: MeasureRecord, last: Boolean, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min).testTag(ActsTags.act(act.id))) {
        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(6.dp))
            Box(Modifier.size(10.dp).background(palette.ink, CircleShape))
            if (!last) Box(Modifier.width(2.dp).weight(1f).background(palette.border)) else Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(act.date.exactDay?.toFrench() ?: act.date.toFrench(), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    Text(kindLabel(act), style = MaterialTheme.typography.titleSmall, color = palette.ink)
                }
                Spacer(Modifier.width(10.dp))
                PositionWord(act.position)
            }
            Spacer(Modifier.height(2.dp))
            Text(actText(act), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            record.contradicted(act)?.let { other ->
                Spacer(Modifier.height(4.dp))
                ContradictionMark(act, other)
            }
            val sourceLabel = when {
                act.kind == ActKind.VOTE -> stringResource(Res.string.acts_source_vote)
                act.kind == ActKind.PROGRAMME && act.reference != null -> stringResource(Res.string.acts_source_programme, act.reference.orEmpty())
                else -> stringResource(Res.string.acts_source)
            }
            PpfTextLink(
                text = sourceLabel,
                onClick = { open(act.source.url) },
                modifier = Modifier.testTag(ActsTags.source(act.id)),
                describe = stringResource(Res.string.acts_source_named, act.source.title),
            )
        }
    }
}

/** The quiet line at the foot of both pages: the rule, and the [EXEMPLE] mark when the persons are invented. */
@Composable
internal fun ActsFootnote(example: Boolean, comparison: Boolean, modifier: Modifier = Modifier) {
    val rule = stringResource(if (comparison) Res.string.acts_rule_comparison else Res.string.acts_rule_page)
    val mark = if (example) " " + stringResource(if (comparison) Res.string.acts_example_persons else Res.string.acts_example_person) else " " + stringResource(Res.string.acts_ai_written)
    Text(rule + mark, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted, modifier = modifier.testTag(ActsTags.EXAMPLE_NOTE))
}
