package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.Holding
import org.politisationpopulairefrancaise.core.elections.candidat.IncomeTable
import org.politisationpopulairefrancaise.core.elections.candidat.MoneyLine
import org.politisationpopulairefrancaise.core.elections.candidat.MoneySection
import org.politisationpopulairefrancaise.core.elections.candidat.MoneyState
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.SourceLine

/*
 * The tab « Argent et intérêts » (contract, section 10.7). Six sections, in the same order for everyone, each one
 * said empty when it is: remunerations, declared incomes, functions and participations, assets, integrity,
 * campaigns. Each line with its value as the source writes it, its state in words, its date and its source. No word
 * of PPF that qualifies, no colour, nothing put forward, no link drawn with a vote: completeness and equal treatment
 * do the work. Never a name of a spouse, an address, an account or a collaborator.
 */
internal fun LazyListScope.moneyTab(profile: CandidateProfile) {
    val money = profile.money
    item(key = "money-intro") {
        Column(Modifier.fillMaxWidth()) {
            Quiet(stringResource(Res.string.candidat_money_intro))
            Text(stringResource(Res.string.candidat_money_never_shown), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted, modifier = Modifier.padding(top = 4.dp))
        }
    }
    MoneySection.entries.forEach { section ->
        item(key = "money-${section.id}") {
            InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.section(section.id))) {
                BlockTitle(stringResource(section.title))
                when (section) {
                    MoneySection.REMUNERATION -> Lines(money.remuneration, profile)
                    MoneySection.INCOME -> Income(money.income, profile)
                    MoneySection.FUNCTIONS -> {
                        FilterTitle(stringResource(Res.string.candidat_money_functions_title))
                        Lines(money.functions, profile)
                        Spacer(Modifier.height(8.dp))
                        FilterTitle(stringResource(Res.string.candidat_money_holdings))
                        if (money.holdings.isEmpty()) Quiet(stringResource(Res.string.candidat_money_holdings_none)) else money.holdings.forEachIndexed { index, holding ->
                            if (index > 0) HorizontalDivider(color = PpfTheme.palette.borderStrong, modifier = Modifier.padding(vertical = 6.dp))
                            HoldingView(holding)
                        }
                    }
                    MoneySection.ASSETS -> Lines(money.assets, profile)
                    MoneySection.INTEGRITY -> Lines(money.integrity, profile)
                    MoneySection.CAMPAIGNS -> Lines(money.campaigns, profile)
                }
            }
        }
    }
}

internal val MoneySection.title: StringResource get() = when (this) {
    MoneySection.REMUNERATION -> Res.string.candidat_money_remuneration
    MoneySection.INCOME -> Res.string.candidat_money_income
    MoneySection.FUNCTIONS -> Res.string.candidat_money_functions
    MoneySection.ASSETS -> Res.string.candidat_money_assets
    MoneySection.INTEGRITY -> Res.string.candidat_money_integrity
    MoneySection.CAMPAIGNS -> Res.string.candidat_money_campaigns
}

internal val MoneyState.label: StringResource get() = when (this) {
    MoneyState.OFFICIAL_SCALE -> Res.string.candidat_state_official
    MoneyState.DECLARED -> Res.string.candidat_state_declared
    MoneyState.NOTHING_DECLARED -> Res.string.candidat_state_nothing
    MoneyState.NOT_CHECKED_BY_HATVP -> Res.string.candidat_state_unchecked
    MoneyState.PUBLICATION_PLANNED -> Res.string.candidat_state_planned
    MoneyState.NOT_PUBLIC -> Res.string.candidat_state_not_public
}

@Composable
private fun Lines(lines: List<MoneyLine>, profile: CandidateProfile) {
    if (lines.isEmpty()) {
        Quiet(stringResource(Res.string.candidat_money_section_none, profile.today.toFrench()))
        return
    }
    lines.forEachIndexed { index, line ->
        if (index > 0) HorizontalDivider(color = PpfTheme.palette.borderStrong, modifier = Modifier.padding(vertical = 6.dp))
        MoneyLineView(line)
    }
}

/** One line: what it is, its value as written by the source, its state in words, its date, its fixed note, its source. */
@Composable
internal fun MoneyLineView(line: MoneyLine) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
        Text(line.label, style = MaterialTheme.typography.labelLarge, color = palette.inkMuted)
        line.value?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
        val date = line.date
        Text(
            when {
                line.state == MoneyState.PUBLICATION_PLANNED && date != null -> stringResource(Res.string.candidat_money_planned, date.toFrench())
                date != null -> stringResource(line.state.label) + " · " + stringResource(Res.string.candidat_money_dated, date.toFrench())
                else -> stringResource(line.state.label)
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkMuted,
        )
        line.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
    line.source?.let { SourceLine(it) }
}

/** The incomes declared, one row per activity, one column per year, the latest year first; a blank where nothing is declared. */
@Composable
private fun Income(table: IncomeTable?, profile: CandidateProfile) {
    val palette = PpfTheme.palette
    if (table == null) {
        Quiet(stringResource(Res.string.candidat_money_income_none, profile.today.toFrench()))
        return
    }
    Text(stringResource(Res.string.candidat_money_income_note), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
    val years = table.years.sortedDescending()
    // Five years and their activities may be wider than a phone: the table scrolls sideways, its first column with it.
    Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp).testTag(CandidateTags.block("revenus"))) {
        Row(Modifier.padding(vertical = 4.dp)) {
            Text(stringResource(Res.string.candidat_money_activity), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, modifier = Modifier.width(ACTIVITY))
            years.forEach { Text(it.toString(), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, textAlign = TextAlign.End, modifier = Modifier.width(AMOUNT)) }
        }
        table.rows.forEach { row ->
            HorizontalDivider(color = palette.borderStrong, modifier = Modifier.width(ACTIVITY + AMOUNT * years.size))
            Row(Modifier.padding(vertical = 6.dp).semantics(mergeDescendants = true) { }) {
                Text(row.activity, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(ACTIVITY))
                years.forEach { year -> Text(row.byYear[year].orEmpty(), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.width(AMOUNT)) }
            }
        }
    }
    table.date?.let { Text(stringResource(Res.string.candidat_money_dated, it.toFrench()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    table.source?.let { SourceLine(it) }
}

private val ACTIVITY = 180.dp
private val AMOUNT = 96.dp

/** A participation in a company, as declared: the company, the shares, the part of the capital, the value. */
@Composable
private fun HoldingView(holding: Holding) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
        Text(holding.company, style = MaterialTheme.typography.titleSmall)
        holding.shares?.let { Text(stringResource(Res.string.candidat_money_holding_shares, it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        holding.percent?.let { Text(stringResource(Res.string.candidat_money_holding_percent, it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        holding.value?.let { Text(stringResource(Res.string.candidat_money_holding_value, it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        holding.date?.let { Text(stringResource(Res.string.candidat_money_dated, it.toFrench()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
    holding.source?.let { SourceLine(it) }
}
