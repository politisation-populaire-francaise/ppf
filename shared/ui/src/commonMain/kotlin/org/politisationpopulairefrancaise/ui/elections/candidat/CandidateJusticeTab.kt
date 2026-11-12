package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateCase
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.justice.AccusationNature
import org.politisationpopulairefrancaise.core.elections.justice.AccusationOutcome
import org.politisationpopulairefrancaise.core.elections.justice.JusticeCount
import org.politisationpopulairefrancaise.core.elections.justice.JusticeDomain
import org.politisationpopulairefrancaise.core.elections.justice.JusticeSection
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The tab « Affaires judiciaires » (owner's decisions of 12 November 2026, contract sections 10.4 and 10.6), by the
 * method M17 of the cahier fonctionnel, on the domains, sections, accusations and numbers of the ballots lot. Four
 * sections in the same order for everyone: the violences and the sexist and sexual violences first, with their
 * heading, their pictogram and their numbers, then probity and public money, the exercise of the functions, the
 * other offences. Each section gives its four numbers, counted the same way for everyone (never added into a total),
 * then the final convictions with the sentence pronounced and served, the procedures in course with their exact,
 * dated stage, the public accusations (always « allégué », always attributed, with the answer of the person and what
 * became of them), the acquittals, dismissals and cases closed. Being put first is a matter of place: no red, no mark
 * of alert, the stages and statuses in full words.
 */
internal fun LazyListScope.justiceTab(profile: CandidateProfile, state: CandidateSheetState) {
    item(key = "justice-intro") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Quiet(stringResource(Res.string.candidat_justice_intro))
            Inset(Modifier.fillMaxWidth()) { Text(stringResource(Res.string.voir_presumption), style = MaterialTheme.typography.bodySmall) }
            Text(stringResource(Res.string.candidat_justice_rule), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
        }
    }
    profile.justice.sections.forEach { content ->
        val section = content.section
        item(key = "justice-head-${section.id}") { SectionHead(section, content.counts) }
        if (content.counts.isEmpty) {
            item(key = "justice-empty-${section.id}") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_justice_section_none, profile.today.toFrench())) } }
            return@forEach
        }
        group(section, "definitives", Res.string.candidat_justice_final, content.finalConvictions, state)
        group(section, "en-cours", Res.string.candidat_justice_ongoing, content.ongoing, state)
        if (content.accusations.isNotEmpty()) {
            item(key = "justice-${section.id}-accusations-head") { GroupHead(stringResource(Res.string.candidat_justice_accusations)) }
            items(count = content.accusations.size, key = { "justice-${section.id}-accusation-$it" }) { index ->
                AccusationCard(content.accusations[index], Modifier.testTag(CandidateTags.entry("accusation-${section.id}-$index")))
            }
        }
        group(section, "sans-condamnation", Res.string.candidat_justice_ended, content.endedWithoutConviction, state)
    }
}

/** The cases of one outcome in one section, under their small heading; nothing when there is none (the numbers say 0). */
private fun LazyListScope.group(section: JusticeSection, id: String, title: StringResource, cases: List<CandidateCase>, state: CandidateSheetState) {
    if (cases.isEmpty()) return
    item(key = "justice-${section.id}-$id-head") { GroupHead(stringResource(title)) }
    items(count = cases.size, key = { "justice-${cases[it].fact.address.identifier}" }) { index -> CaseCard(cases[index], state) }
}

/** The heading of a section: its pictogram, its words, and its four numbers in one sentence. */
@Composable
private fun SectionHead(section: JusticeSection, counts: JusticeCount) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).testTag(CandidateTags.section(section.id))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(section.icon, contentDescription = null, tint = palette.brand, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(section.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        }
        Text(countsLine(counts), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun GroupHead(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = PpfTheme.palette.inkMuted, modifier = Modifier.padding(top = 4.dp).semantics { heading() })
}

/** The four numbers of a section, in the same words for everyone. */
@Composable
internal fun countsLine(counts: JusticeCount): String =
    stringResource(Res.string.candidat_justice_counts, counts.finalConvictions, counts.ongoingProcedures, counts.publicAccusations, counts.endedWithoutConviction)

/** A judicial case: its date, its domain, its title and stage in words; the sentences in sight; the rest unfolds. */
@Composable
private fun CaseCard(case: CandidateCase, state: CandidateSheetState) {
    val fact = case.fact
    val key = "justice-${fact.address.identifier}"
    val domain = case.domain
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry(key))) {
        Text(fact.date.toFrench(), style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkSubtle)
        Text(
            if (domain != null) stringResource(Res.string.candidat_domain_line, stringResource(domain.label)) else stringResource(Res.string.candidat_domain_missing),
            style = MaterialTheme.typography.labelMedium,
            color = PpfTheme.palette.inkSubtle,
        )
        Spacer(Modifier.height(2.dp))
        // The sentence pronounced and the one actually served stay in sight, not behind « Détail et sources ».
        FactRow(fact, key, state, showSentence = false)
        fact.sentence?.let { Text(stringResource(Res.string.voir_sentence, it), style = MaterialTheme.typography.bodyMedium) }
        fact.sentenceServed?.let { Text(stringResource(Res.string.voir_sentence_served, it), style = MaterialTheme.typography.bodyMedium) }
    }
}

/**
 * A public accusation: « Allégué », its date and domain, its nature, « Selon … » as the source says it, the number of
 * persons who accuse as the source gives it, the short quotation of the source, the public answer of the person,
 * what became of it, the source (medium and day on the screen; the exact title stays in the data). Nothing else, no
 * adjective (loi du 29 juillet 1881: only the attribution, the answer and the restraint protect a reproduction).
 */
@Composable
private fun AccusationCard(accusation: PublicAccusation, modifier: Modifier) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    InfoCard(modifier.fillMaxWidth()) {
        Text(
            listOf(stringResource(Res.string.candidat_accusation_status), accusation.date.toFrench(), stringResource(accusation.domain.label)).joinToString(" · "),
            style = MaterialTheme.typography.labelMedium,
            color = palette.inkSubtle,
        )
        Spacer(Modifier.height(2.dp))
        Text(stringResource(accusation.nature.label), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(Res.string.candidat_accusation_according, accusation.accuser), style = MaterialTheme.typography.bodyMedium)
        val accusers = accusation.accuserCount
        Text(
            if (accusers != null) pluralStringResource(Res.plurals.candidat_accusation_accusers, accusers, accusers) else stringResource(Res.string.candidat_accusation_accusers_unknown),
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkMuted,
        )
        accusation.quote?.let { NeutralQuote(accusation.source.medium, it, Modifier.padding(top = 6.dp)) }
        Spacer(Modifier.height(6.dp))
        val response = accusation.response
        if (response != null) {
            NeutralQuote(stringResource(Res.string.candidat_accusation_response_on, response.day.toFrench()), response.quote)
            PpfTextButton(onClick = { open(response.url) }, text = stringResource(Res.string.candidat_accusation_response_open))
        } else {
            Text(stringResource(Res.string.candidat_accusation_no_response), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        val followUp = accusation.followUp
        Text(
            if (followUp.outcome == AccusationOutcome.NONE_KNOWN) {
                stringResource(Res.string.candidat_accusation_follow_up_none)
            } else {
                stringResource(Res.string.candidat_accusation_follow_up, listOfNotNull(stringResource(followUp.outcome.label), followUp.day?.toFrench()).joinToString(", "))
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkMuted,
            modifier = Modifier.padding(top = 4.dp),
        )
        followUp.url?.let { url -> PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.candidat_accusation_follow_up_open)) }
        Text(
            stringResource(Res.string.candidat_accusation_source_line, accusation.source.medium, accusation.source.publishedOn.toFrench()),
            style = MaterialTheme.typography.labelMedium,
            color = palette.inkSubtle,
            modifier = Modifier.padding(top = 4.dp),
        )
        PpfTextButton(onClick = { open(accusation.source.url) }, text = stringResource(Res.string.candidat_accusation_source_open))
    }
}

/** The stable identifier of a section, for the tests and the links. */
internal val JusticeSection.id: String get() = when (this) {
    JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE -> "violences-et-vss"
    JusticeSection.PROBITY -> "probite-et-argent-public"
    JusticeSection.DUTIES -> "exercice-des-fonctions"
    JusticeSection.OTHER -> "autres-infractions"
}

internal val JusticeSection.title: StringResource get() = when (this) {
    JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE -> Res.string.candidat_justice_violence
    JusticeSection.PROBITY -> Res.string.candidat_justice_probity
    JusticeSection.DUTIES -> Res.string.candidat_justice_office
    JusticeSection.OTHER -> Res.string.candidat_justice_other
}

/** The pictogram of a section, in the brand colour like every other: its place says it comes first, not a colour. */
internal val JusticeSection.icon: ImageVector get() = when (this) {
    JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE -> Lucide.ShieldCheck
    JusticeSection.PROBITY -> Lucide.Landmark
    JusticeSection.DUTIES -> Lucide.ScrollText
    JusticeSection.OTHER -> Lucide.Flag
}

internal val JusticeDomain.label: StringResource get() = when (this) {
    JusticeDomain.VIOLENCE -> Res.string.candidat_domain_violence
    JusticeDomain.SEXUAL_VIOLENCE -> Res.string.candidat_domain_sexual
    JusticeDomain.PROBITY -> Res.string.candidat_domain_probity
    JusticeDomain.DUTIES -> Res.string.candidat_domain_office
    JusticeDomain.OTHER -> Res.string.candidat_domain_other
}

internal val AccusationNature.label: StringResource get() = when (this) {
    AccusationNature.PUBLIC_COMPLAINT -> Res.string.candidat_accusation_complaint
    AccusationNature.PUBLIC_TESTIMONY -> Res.string.candidat_accusation_testimony
    AccusationNature.PRESS_INVESTIGATION -> Res.string.candidat_accusation_investigation
}

internal val AccusationOutcome.label: StringResource get() = when (this) {
    AccusationOutcome.NONE_KNOWN -> Res.string.candidat_follow_none
    AccusationOutcome.COMPLAINT -> Res.string.candidat_follow_complaint
    AccusationOutcome.INVESTIGATION -> Res.string.candidat_follow_investigation
    AccusationOutcome.NO_FURTHER_ACTION -> Res.string.candidat_follow_no_further_action
    AccusationOutcome.DISMISSAL -> Res.string.candidat_follow_dismissal
    AccusationOutcome.ACQUITTAL -> Res.string.candidat_follow_acquittal
    AccusationOutcome.CONVICTION -> Res.string.candidat_follow_conviction
    AccusationOutcome.FALSE_ACCUSATION_CONVICTION -> Res.string.candidat_follow_slander
}
