package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.argent.ActivityKind
import org.politisationpopulairefrancaise.core.elections.argent.AllowancePeriod
import org.politisationpopulairefrancaise.core.elections.argent.AmountBasis
import org.politisationpopulairefrancaise.core.elections.argent.AssetCategory
import org.politisationpopulairefrancaise.core.elections.argent.Assembly
import org.politisationpopulairefrancaise.core.elections.argent.CampaignVerdict
import org.politisationpopulairefrancaise.core.elections.argent.ReconversionVerdict
import org.politisationpopulairefrancaise.core.elections.comparateur.EntryOrigin
import org.politisationpopulairefrancaise.core.elections.comparateur.PublishedEntry
import org.politisationpopulairefrancaise.core.elections.justice.AccusationNature
import org.politisationpopulairefrancaise.core.elections.justice.AccusationOutcome
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/*
 * The words of the lines of « Argent et intérêts » and of « Activité au Parlement », from the records of the ballots
 * block they were copied from. The figures stay as published; only the words around them are the screen's.
 */

private val AmountBasis.words: StringResource?
    get() = when (this) {
        AmountBasis.GROSS -> Res.string.elections_cmp_money_gross
        AmountBasis.NET -> Res.string.elections_cmp_money_net
        AmountBasis.AS_PUBLISHED -> null
    }

private val AllowancePeriod.words: StringResource
    get() = when (this) {
        AllowancePeriod.MONTH -> Res.string.elections_cmp_money_per_month
        AllowancePeriod.YEAR -> Res.string.elections_cmp_money_per_year
    }

private val AssetCategory.words: StringResource
    get() = when (this) {
        AssetCategory.REAL_ESTATE -> Res.string.elections_cmp_asset_real_estate
        AssetCategory.SECURITIES -> Res.string.elections_cmp_asset_securities
        AssetCategory.LIFE_INSURANCE -> Res.string.elections_cmp_asset_life_insurance
        AssetCategory.BANK_DEPOSITS -> Res.string.elections_cmp_asset_deposits
        AssetCategory.VEHICLES -> Res.string.elections_cmp_asset_vehicles
        AssetCategory.BUSINESSES -> Res.string.elections_cmp_asset_businesses
        AssetCategory.OTHER -> Res.string.elections_cmp_asset_other
        AssetCategory.DEBTS -> Res.string.elections_cmp_asset_debts
    }

private val ActivityKind.words: StringResource
    get() = when (this) {
        ActivityKind.BILLS_TABLED -> Res.string.elections_cmp_activity_bills
        ActivityKind.AMENDMENTS_TABLED -> Res.string.elections_cmp_activity_amendments_tabled
        ActivityKind.AMENDMENTS_ADOPTED -> Res.string.elections_cmp_activity_amendments_adopted
        ActivityKind.WRITTEN_QUESTIONS -> Res.string.elections_cmp_activity_written_questions
        ActivityKind.ORAL_QUESTIONS -> Res.string.elections_cmp_activity_oral_questions
        ActivityKind.INTERVENTIONS -> Res.string.elections_cmp_activity_interventions
        ActivityKind.REPORTS -> Res.string.elections_cmp_activity_reports
    }

private val Assembly.words: StringResource
    get() = when (this) {
        Assembly.NATIONAL_ASSEMBLY -> Res.string.elections_cmp_votes_an
        Assembly.SENATE -> Res.string.elections_cmp_votes_senat
        Assembly.GOVERNMENT -> Res.string.elections_cmp_register_government
        Assembly.EUROPEAN_PARLIAMENT -> Res.string.elections_cmp_votes_pe
    }

private val CampaignVerdict.words: StringResource
    get() = when (this) {
        CampaignVerdict.APPROVED -> Res.string.elections_cmp_campaign_approved
        CampaignVerdict.APPROVED_AFTER_REFORMATION -> Res.string.elections_cmp_campaign_reformed
        CampaignVerdict.REJECTED -> Res.string.elections_cmp_campaign_rejected
    }

private val ReconversionVerdict.words: StringResource
    get() = when (this) {
        ReconversionVerdict.INCOMPATIBLE -> Res.string.elections_cmp_reconversion_incompatible
        ReconversionVerdict.WITH_RESERVATIONS -> Res.string.elections_cmp_reconversion_reserves
    }

internal val AccusationNature.words: StringResource
    get() = when (this) {
        AccusationNature.PUBLIC_COMPLAINT -> Res.string.elections_cmp_accusation_complaint
        AccusationNature.PUBLIC_TESTIMONY -> Res.string.elections_cmp_accusation_testimony
        AccusationNature.PRESS_INVESTIGATION -> Res.string.elections_cmp_accusation_investigation
    }

internal val AccusationOutcome.words: StringResource
    get() = when (this) {
        AccusationOutcome.NONE_KNOWN -> Res.string.elections_cmp_accusation_no_outcome
        AccusationOutcome.COMPLAINT -> Res.string.elections_cmp_outcome_complaint
        AccusationOutcome.INVESTIGATION -> Res.string.elections_cmp_outcome_investigation
        AccusationOutcome.NO_FURTHER_ACTION -> Res.string.elections_cmp_outcome_no_further_action
        AccusationOutcome.DISMISSAL -> Res.string.elections_cmp_outcome_dismissal
        AccusationOutcome.ACQUITTAL -> Res.string.elections_cmp_outcome_acquittal
        AccusationOutcome.CONVICTION -> Res.string.elections_cmp_outcome_conviction
        AccusationOutcome.FALSE_ACCUSATION_CONVICTION -> Res.string.elections_cmp_outcome_false_accusation
    }

/** What a line is, in the words of the screen when the source gives a code (a category, a kind of activity). */
@Composable
internal fun entryText(entry: PublishedEntry): String? = when (val origin = entry.origin) {
    is EntryOrigin.AssetTotal -> stringResource(origin.category.words)
    is EntryOrigin.Activity -> stringResource(origin.count.kind.words)
    is EntryOrigin.Income -> stringResource(Res.string.elections_cmp_income_line, origin.income.activity.withoutExample(), origin.income.year)
    is EntryOrigin.Flow -> stringResource(Res.string.elections_cmp_income_line, origin.flow.party.withoutExample(), origin.flow.year)
    else -> entry.text.withoutExample().ifBlank { null }
}

/** The value of a line: the figure as published, with the words that say what it is (« 5 953,34 € nets par mois »). */
@Composable
internal fun entryValue(entry: PublishedEntry): String? = when (val origin = entry.origin) {
    is EntryOrigin.Allowance -> listOfNotNull(
        origin.item.amount.toFrench(),
        origin.item.basis.words?.let { stringResource(it) },
        stringResource(origin.item.period.words),
    ).joinToString(" ")
    is EntryOrigin.Shares -> listOfNotNull(
        origin.holding.shares?.let { stringResource(Res.string.elections_cmp_holding_shares, it.toString()) },
        origin.holding.percentage?.toFrench(),
        origin.holding.value?.let { stringResource(Res.string.elections_cmp_holding_value, it.toFrench()) },
    ).joinToString(" · ").ifEmpty { null }
    is EntryOrigin.Recusal -> stringResource(origin.deport.register.words)
    is EntryOrigin.Reconversion -> stringResource(origin.opinion.verdict.words)
    is EntryOrigin.Campaign -> stringResource(origin.accounts.decision.verdict.words)
    else -> entry.value?.withoutExample()
}

/** The rest of a line, in its detail: what the short value leaves out, never anything the source does not give. */
@Composable
internal fun EntryDetailView(entry: PublishedEntry) {
    val palette = PpfTheme.palette
    val lines = mutableListOf<String>()
    when (val origin = entry.origin) {
        is EntryOrigin.Allowance -> lines += stringResource(Res.string.elections_cmp_money_source_date, origin.item.sourceDate.toFrench())
        is EntryOrigin.Director -> {
            origin.directorship.period?.let { lines += stringResource(Res.string.elections_cmp_money_period, it.withoutExample()) }
            origin.directorship.remuneration?.let { lines += stringResource(Res.string.elections_cmp_money_remuneration, it.toFrench()) }
        }
        is EntryOrigin.Shares -> origin.holding.remuneration?.let { lines += stringResource(Res.string.elections_cmp_money_remuneration, it.toFrench()) }
        is EntryOrigin.Present -> origin.gift.legalPersonDonor?.let { lines += stringResource(Res.string.elections_cmp_gift_donor, it.withoutExample()) }
        is EntryOrigin.Campaign -> {
            origin.accounts.expenses?.let { lines += stringResource(Res.string.elections_cmp_campaign_expenses, it.toFrench()) }
            origin.accounts.refund?.let { lines += stringResource(Res.string.elections_cmp_campaign_refund, it.toFrench()) }
            origin.accounts.ceiling?.let { lines += stringResource(Res.string.elections_cmp_campaign_ceiling, it.toFrench()) }
        }
        is EntryOrigin.Activity -> {
            lines += stringResource(origin.activity.assembly.words)
            lines += stringResource(
                Res.string.elections_cmp_activity_period,
                origin.activity.from.toFrench(),
                origin.activity.to?.toFrench() ?: stringResource(Res.string.elections_cmp_activity_until_now),
            )
            lines += stringResource(Res.string.elections_cmp_activity_read_on, origin.count.readOn.toFrenchShort())
        }
        else -> Unit
    }
    if (lines.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
}
