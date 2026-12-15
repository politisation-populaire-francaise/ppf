package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.argent.AllowanceItem
import org.politisationpopulairefrancaise.core.elections.argent.AllowancePeriod
import org.politisationpopulairefrancaise.core.elections.argent.AmountBasis
import org.politisationpopulairefrancaise.core.elections.argent.AssetCategory
import org.politisationpopulairefrancaise.core.elections.argent.Assembly
import org.politisationpopulairefrancaise.core.elections.argent.CampaignVerdict
import org.politisationpopulairefrancaise.core.elections.argent.InterestSection
import org.politisationpopulairefrancaise.core.elections.argent.InterestsDeclaration
import org.politisationpopulairefrancaise.core.elections.argent.PersonRegister
import org.politisationpopulairefrancaise.core.elections.argent.ReconversionVerdict
import org.politisationpopulairefrancaise.core.elections.argent.RegisterKind
import org.politisationpopulairefrancaise.core.elections.candidat.AssetsStatus
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.MoneySection
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The tab « Argent et intérêts » (contract, section 10.7), on the catalog of the ballots lot. Six sections, in the
 * same order for everyone, each one said empty when it is: remunerations, declared incomes, functions and
 * participations, assets, integrity, campaigns. Each line with its value as the source writes it, its state in
 * words, its date and the link to its source. No word of PPF that qualifies, no colour, nothing put forward, no link
 * drawn with a vote: completeness and equal treatment do the work. Never a name of a spouse, an address, an account
 * or a collaborator; never the activity of the spouse either (owner's answer of 12 November 2026: « Non »).
 */
internal fun LazyListScope.moneyTab(profile: CandidateProfile, state: CandidateSheetState) {
    // One short sentence in sight; the method, the acronyms and what is never shown one touch away.
    item(key = "money-intro") {
        Column(Modifier.fillMaxWidth()) {
            Quiet(stringResource(Res.string.candidat_money_intro))
            ReadingNotes(
                listOf(stringResource(Res.string.candidat_money_method), stringResource(Res.string.candidat_money_never_shown)),
                state,
                key = "lecture-argent",
                showLabel = stringResource(Res.string.candidat_reading_page_show),
            )
        }
    }
    MoneySection.entries.forEach { section ->
        item(key = "money-${section.id}") {
            InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.section(section.id))) {
                BlockTitle(stringResource(section.title))
                when (section) {
                    MoneySection.REMUNERATION -> Remuneration(profile)
                    MoneySection.INCOME -> Income(profile)
                    MoneySection.FUNCTIONS -> Functions(profile)
                    MoneySection.ASSETS -> Assets(profile)
                    MoneySection.INTEGRITY -> Integrity(profile)
                    MoneySection.CAMPAIGNS -> Campaigns(profile)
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

/**
 * One line: what it is, its value, a quieter detail (state, date, fixed note), and the link to its source, short on
 * screen and named for screen readers (« Voir la source : Indemnité parlementaire »). [valueStyle] lets a value that
 * is a sentence, not a figure, read at the size of the text.
 */
@Composable
private fun Line(label: String, value: String?, detail: List<String>, url: String?, valueStyle: TextStyle = MaterialTheme.typography.titleSmall) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) { }) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = palette.inkMuted)
        value?.let { Text(it, style = valueStyle, color = palette.ink) }
        detail.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
    url?.let {
        val describe = stringResource(Res.string.candidat_money_source_named, label)
        PpfTextButton(onClick = { open(it) }, text = stringResource(Res.string.candidat_money_source), modifier = Modifier.semantics { contentDescription = describe })
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(color = PpfTheme.palette.borderStrong, modifier = Modifier.padding(vertical = 4.dp))
}

/** An empty section: under its title, « Rien de publié au 12 nov. 2026 » on one line, the same for everyone. */
@Composable
private fun None(profile: CandidateProfile) = Quiet(nothingOn(profile.today))

// ---------------------------------------------------------------------------------------------
// Remunerations: the official scale of the current mandate

@Composable
private fun Remuneration(profile: CandidateProfile) {
    val scale = profile.money.scale ?: return None(profile)
    scale.items.forEachIndexed { index, item ->
        if (index > 0) Divider()
        Line(
            label = item.label,
            value = allowanceValue(item),
            detail = listOfNotNull(
                stringResource(Res.string.candidat_state_official) + " · " + stringResource(Res.string.candidat_money_dated, item.sourceDate.toFrench()),
                stringResource(Res.string.candidat_money_not_salary).takeIf { item.kind.notASalary },
            ),
            url = item.url,
        )
    }
}

/** « 5 953,34 € nets par mois »: the amount as published, its basis and its period, in words. */
@Composable
internal fun allowanceValue(item: AllowanceItem): String {
    val basis = when (item.basis) {
        AmountBasis.GROSS -> stringResource(Res.string.candidat_money_gross)
        AmountBasis.NET -> stringResource(Res.string.candidat_money_net)
        AmountBasis.AS_PUBLISHED -> null
    }
    val period = stringResource(if (item.period == AllowancePeriod.MONTH) Res.string.candidat_money_per_month else Res.string.candidat_money_per_year)
    return listOfNotNull(item.amount.toFrench(), basis, period).joinToString(" ")
}

// ---------------------------------------------------------------------------------------------
// Declared incomes: one row per activity, one column per year, the latest year first

@Composable
private fun Income(profile: CandidateProfile) {
    val palette = PpfTheme.palette
    val interests = profile.money.interests
    if (interests == null) {
        Quiet(stringResource(Res.string.candidat_money_income_none, profile.today.toFrenchShort()))
        return
    }
    DeclarationHead(interests)
    if (InterestSection.INCOMES in interests.declaredNone || interests.incomes.isEmpty()) {
        Text(stringResource(Res.string.candidat_state_nothing), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        return
    }
    Text(stringResource(Res.string.candidat_money_income_note), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
    val years = interests.incomes.map { it.year }.distinct().sortedDescending()
    val activities = interests.incomes.map { it.activity }.distinct()
    val noneWord = stringResource(Res.string.candidat_money_none_word)
    // A year without a line for an activity: a visible dash, said in words (never « non déclaré », which would suggest an omission).
    val emptyCell = stringResource(Res.string.candidat_money_cell_empty)
    val emptySpoken = stringResource(Res.string.candidat_money_cell_empty_spoken)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val tableWidth = ACTIVITY + AMOUNT * years.size
        val wider = tableWidth > maxWidth
        Column(Modifier.fillMaxWidth()) {
            // Five years and their activities may be wider than a phone: the table scrolls sideways, and says so.
            if (wider) {
                Text(stringResource(Res.string.candidat_money_table_scroll), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 4.dp))
            }
            Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp).testTag(CandidateTags.block("revenus"))) {
                Row(Modifier.padding(vertical = 4.dp)) {
                    Text(stringResource(Res.string.candidat_money_activity), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, modifier = Modifier.width(ACTIVITY))
                    years.forEach { Text(it.toString(), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, textAlign = TextAlign.End, modifier = Modifier.width(AMOUNT)) }
                }
                activities.forEach { activity ->
                    // Each cell as shown, and as heard: « néant » is written as declared.
                    val cells = years.map { year ->
                        val amount = interests.incomes.firstOrNull { it.activity == activity && it.year == year }?.let { line -> line.netBeforeTax?.toFrench() ?: noneWord }
                        if (amount == null) emptyCell to emptySpoken else amount to amount
                    }
                    // Screen readers hear the row with its years: « Député : 2025, 85 000 € ; 2024, … ».
                    val spoken = stringResource(Res.string.candidat_money_row_description, activity, years.zip(cells).joinToString(" ; ") { (year, cell) -> "$year, ${cell.second}" })
                    HorizontalDivider(color = palette.borderStrong, modifier = Modifier.width(tableWidth))
                    Row(Modifier.padding(vertical = 6.dp).clearAndSetSemantics { contentDescription = spoken }) {
                        Text(activity, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(ACTIVITY))
                        cells.forEach { cell ->
                            Text(cell.first, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.width(AMOUNT))
                        }
                    }
                }
            }
        }
    }
}

private val ACTIVITY = 180.dp
private val AMOUNT = 104.dp

/** The declaration itself: filed on, updated on, its page, and « non contrôlée » for a candidate's own. */
@Composable
private fun DeclarationHead(interests: InterestsDeclaration) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    val declaration = interests.declaration
    Text(
        listOfNotNull(
            stringResource(Res.string.candidat_money_filed_on, declaration.filedOn.toFrench()),
            declaration.updatedOn?.let { stringResource(Res.string.candidat_money_dated, it.toFrench()) },
            stringResource(Res.string.candidat_state_unchecked).takeIf { interests.uncheckedByHatvp },
        ).joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = palette.inkMuted,
    )
    PpfTextButton(onClick = { open(declaration.url) }, text = stringResource(Res.string.candidat_money_declaration_open))
}

// ---------------------------------------------------------------------------------------------
// Functions and participations

@Composable
private fun Functions(profile: CandidateProfile) {
    val interests = profile.money.interests ?: return None(profile)
    FilterTitle(stringResource(Res.string.candidat_money_functions_title))
    if (InterestSection.DIRECTORSHIPS in interests.declaredNone || interests.directorships.isEmpty()) {
        Quiet(stringResource(Res.string.candidat_state_nothing))
    } else {
        interests.directorships.forEachIndexed { index, d ->
            if (index > 0) Divider()
            Line(
                label = d.organisation,
                value = d.function,
                detail = listOfNotNull(d.period, d.remuneration?.let { stringResource(Res.string.candidat_money_remuneration_of, it.toFrench()) }, stringResource(Res.string.candidat_state_declared)),
                url = null,
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    FilterTitle(stringResource(Res.string.candidat_money_holdings))
    if (InterestSection.HOLDINGS in interests.declaredNone || interests.holdings.isEmpty()) {
        Quiet(stringResource(Res.string.candidat_state_nothing))
    } else {
        interests.holdings.forEachIndexed { index, h ->
            if (index > 0) Divider()
            Line(
                label = h.company,
                value = h.value?.let { stringResource(Res.string.candidat_money_holding_value, it.toFrench()) },
                detail = listOfNotNull(
                    h.shares?.let { stringResource(Res.string.candidat_money_holding_shares, FrenchNumbers.format(it.toDouble())) },
                    h.percentage?.let { stringResource(Res.string.candidat_money_holding_percent, it.toFrench()) },
                    h.remuneration?.let { stringResource(Res.string.candidat_money_remuneration_of, it.toFrench()) },
                    stringResource(Res.string.candidat_state_declared),
                ),
                url = null,
            )
        }
    }
    Text(stringResource(Res.string.candidat_money_funds_note), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted, modifier = Modifier.padding(top = 6.dp))
}

// ---------------------------------------------------------------------------------------------
// Assets: published (ministers, candidates), at the prefecture (members of Parliament), announced, or nothing

@Composable
private fun Assets(profile: CandidateProfile) {
    when (val assets = profile.money.assets) {
        is AssetsStatus.Published -> {
            val declaration = assets.declaration
            Text(
                listOfNotNull(
                    stringResource(Res.string.candidat_money_filed_on, declaration.declaration.filedOn.toFrench()),
                    stringResource(Res.string.candidat_state_unchecked).takeIf { declaration.uncheckedByHatvp },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = PpfTheme.palette.inkMuted,
            )
            // The totals by category only, debts included: never the declaration copied or archived by PPF.
            declaration.totals.entries.forEachIndexed { index, (category, amount) ->
                if (index > 0) Divider()
                Line(stringResource(category.label), amount.toFrench(), emptyList(), null)
            }
            val open = rememberOpenUrl()
            PpfTextButton(onClick = { open(declaration.declaration.url) }, text = stringResource(Res.string.candidat_money_declaration_open))
        }
        // The words of the line already say why it is not shown here (« la loi interdit sa diffusion »): said once.
        AssetsStatus.AtThePrefecture -> Line(
            stringResource(Res.string.candidat_money_assets_declaration),
            stringResource(Res.string.candidat_money_prefecture),
            emptyList(),
            null,
            valueStyle = MaterialTheme.typography.bodyMedium,
        )
        is AssetsStatus.Planned -> Line(stringResource(Res.string.candidat_money_assets_declaration), null, listOf(stringResource(Res.string.candidat_money_planned, assets.latest.toFrench())), null)
        AssetsStatus.None -> None(profile)
    }
}

internal val AssetCategory.label: StringResource get() = when (this) {
    AssetCategory.REAL_ESTATE -> Res.string.candidat_asset_real_estate
    AssetCategory.SECURITIES -> Res.string.candidat_asset_securities
    AssetCategory.LIFE_INSURANCE -> Res.string.candidat_asset_life_insurance
    AssetCategory.BANK_DEPOSITS -> Res.string.candidat_asset_deposits
    AssetCategory.VEHICLES -> Res.string.candidat_asset_vehicles
    AssetCategory.BUSINESSES -> Res.string.candidat_asset_businesses
    AssetCategory.OTHER -> Res.string.candidat_asset_other
    AssetCategory.DEBTS -> Res.string.candidat_asset_debts
}

// ---------------------------------------------------------------------------------------------
// Integrity: the four registers, each read on its day; « rien de déclaré » when read and empty

@Composable
private fun Integrity(profile: CandidateProfile) {
    // None of the four read yet: said once, not four times (the title of the section names them).
    if (RegisterKind.entries.all { profile.money.registers[it] == null }) {
        Quiet(stringResource(Res.string.candidat_money_registers_not_read))
        return
    }
    RegisterKind.entries.forEachIndexed { index, kind ->
        if (index > 0) Divider()
        FilterTitle(stringResource(kind.title))
        val register = profile.money.registers[kind]
        if (register == null) {
            Quiet(stringResource(Res.string.candidat_money_register_not_read))
        } else {
            RegisterLines(register)
        }
    }
}

@Composable
private fun RegisterLines(register: PersonRegister) {
    val readOn = stringResource(Res.string.candidat_money_register_read, register.read.readOn.toFrench())
    if (register.isEmpty) {
        Line(stringResource(Res.string.candidat_money_register_empty, register.read.readOn.toFrench()), null, emptyList(), register.read.url)
        return
    }
    register.deports.forEach { Line(stringResource(Res.string.candidat_money_deport_on, it.date.toFrench(), stringResource(it.register.label)), it.subject, listOf(readOn), it.url) }
    register.gifts.forEach { gift ->
        Line(
            stringResource(Res.string.candidat_money_gift_on, gift.date.toFrench()),
            gift.description,
            listOfNotNull(gift.valueAsPublished, gift.legalPersonDonor?.let { stringResource(Res.string.candidat_money_gift_from, it) }, readOn),
            gift.url,
        )
    }
    register.meetings.forEach { Line(stringResource(Res.string.candidat_money_meeting_on, it.date.toFrench()), it.organisation, listOfNotNull(it.subject, readOn), it.url) }
    register.reconversions.forEach {
        Line(stringResource(Res.string.candidat_money_reconversion_on, it.date.toFrench()), it.activity, listOf(stringResource(it.verdict.label), readOn), it.url)
    }
}

internal val RegisterKind.title: StringResource get() = when (this) {
    RegisterKind.DEPORTS -> Res.string.candidat_money_deports
    RegisterKind.GIFTS -> Res.string.candidat_money_gifts
    RegisterKind.MEETINGS -> Res.string.candidat_money_meetings
    RegisterKind.RECONVERSIONS -> Res.string.candidat_money_reconversions
}

internal val ReconversionVerdict.label: StringResource get() = when (this) {
    ReconversionVerdict.INCOMPATIBLE -> Res.string.candidat_money_incompatible
    ReconversionVerdict.WITH_RESERVATIONS -> Res.string.candidat_money_with_reservations
}

internal val Assembly.label: StringResource get() = when (this) {
    Assembly.NATIONAL_ASSEMBLY -> Res.string.candidat_assembly_an
    Assembly.SENATE -> Res.string.candidat_assembly_senate
    Assembly.GOVERNMENT -> Res.string.candidat_assembly_government
    Assembly.EUROPEAN_PARLIAMENT -> Res.string.candidat_assembly_ep
}

// ---------------------------------------------------------------------------------------------
// Campaigns: the accounts and the decision of the CNCCFP, the loans, the flows with the party

@Composable
private fun Campaigns(profile: CandidateProfile) {
    val money = profile.money
    val party = money.partyMoney
    if (money.campaigns.isEmpty() && (party == null || (party.loans.isEmpty() && party.flows.isEmpty()))) return None(profile)
    var first = true
    money.campaigns.forEach { accounts ->
        if (!first) Divider()
        first = false
        Line(
            label = accounts.election.label,
            value = stringResource(accounts.decision.verdict.label),
            detail = listOfNotNull(
                stringResource(Res.string.candidat_money_decision_on, accounts.decision.date.toFrench()),
                accounts.expenses?.let { stringResource(Res.string.candidat_money_expenses, it.toFrench()) },
                accounts.refund?.let { stringResource(Res.string.candidat_money_refund, it.toFrench()) },
                accounts.ceiling?.let { stringResource(Res.string.candidat_money_ceiling, it.toFrench()) },
            ),
            url = accounts.decision.url,
        )
    }
    party?.loans?.forEach { loan ->
        if (!first) Divider()
        first = false
        Line(stringResource(Res.string.candidat_money_loan_on, loan.date.toFrench()), loan.amount.toFrench(), listOf(stringResource(Res.string.candidat_money_lender, loan.lender)), loan.url)
    }
    party?.flows?.forEach { flow ->
        if (!first) Divider()
        first = false
        Line(stringResource(Res.string.candidat_money_flow_in, flow.year, flow.party), flow.net.toFrench(), listOf(stringResource(Res.string.candidat_money_flow_note)), flow.url)
    }
}

internal val CampaignVerdict.label: StringResource get() = when (this) {
    CampaignVerdict.APPROVED -> Res.string.candidat_money_approved
    CampaignVerdict.APPROVED_AFTER_REFORMATION -> Res.string.candidat_money_reformed
    CampaignVerdict.REJECTED -> Res.string.candidat_money_rejected
}
