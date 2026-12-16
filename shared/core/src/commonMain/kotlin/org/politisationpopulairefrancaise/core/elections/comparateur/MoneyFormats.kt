package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.elections.argent.AllowanceItem
import org.politisationpopulairefrancaise.core.elections.argent.AllowanceKind
import org.politisationpopulairefrancaise.core.elections.argent.InterestSection
import org.politisationpopulairefrancaise.core.elections.argent.InterestsDeclaration
import org.politisationpopulairefrancaise.core.elections.argent.MoneyCatalog
import org.politisationpopulairefrancaise.core.elections.argent.PersonRegister
import org.politisationpopulairefrancaise.core.elections.argent.RegisterKind
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.PublicRole
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.core.voir.VoirCatalog

/**
 * « Argent et intérêts » and « Activité au Parlement » read from the money models of the ballots block
 * (`core/elections/argent/`; contract, section 10.7). Every line is copied as published, with its link and its date,
 * the same way for everyone, « néant » included. A format with nothing at all on the device says, for everyone, that
 * PPF does not publish it yet; a register read for a person with no line says « Rien de déclaré au … » (its day).
 */
class MoneyFormats(private val money: MoneyCatalog, private val voir: VoirCatalog) : PendingFormatsSource {
    override fun entriesOf(candidate: ContentAddress, criterion: String): PendingResult? = when (criterion) {
        CriteriaTree.MANDATE_ALLOWANCE -> scale(candidate) { it == AllowanceKind.ALLOWANCE }
        CriteriaTree.FUNCTION_ALLOWANCES -> scale(candidate) { it == AllowanceKind.FUNCTION_ALLOWANCE || it == AllowanceKind.CUMULATION_CEILING }
        CriteriaTree.MANDATE_MEANS -> scale(candidate) { it.notASalary }
        CriteriaTree.DECLARED_INCOME -> interests(candidate, InterestSection.INCOMES) { d ->
            d.incomes.sortedByDescending { it.year }.map { income ->
                entry(d, income.activity, value = income.netBeforeTax?.toFrench(), cents = income.netBeforeTax?.cents, nothing = income.netBeforeTax == null)
                    .copy(year = income.year, origin = EntryOrigin.Income(income))
            }
        }
        CriteriaTree.DIRECTORSHIPS -> interests(candidate, InterestSection.DIRECTORSHIPS) { d ->
            d.directorships.map { entry(d, it.organisation, value = it.function, cents = it.remuneration?.cents).copy(origin = EntryOrigin.Director(it)) }
        }
        CriteriaTree.SHAREHOLDINGS -> interests(candidate, InterestSection.HOLDINGS) { d ->
            d.holdings.map { entry(d, it.company, value = it.value?.toFrench(), cents = it.value?.cents).copy(origin = EntryOrigin.Shares(it)) }
        }
        CriteriaTree.ASSETS -> assets(candidate)
        CriteriaTree.RECUSALS -> register(candidate, RegisterKind.DEPORTS) { r ->
            r.deports.map { PublishedEntry(text = it.subject, date = it.date, url = it.url, sources = source(it.url), origin = EntryOrigin.Recusal(it)) }
        }
        CriteriaTree.GIFTS -> register(candidate, RegisterKind.GIFTS) { r ->
            r.gifts.map { PublishedEntry(text = it.description, value = it.valueAsPublished, date = it.date, url = it.url, sources = source(it.url), origin = EntryOrigin.Present(it)) }
        }
        CriteriaTree.DECLARED_MEETINGS -> register(candidate, RegisterKind.MEETINGS) { r ->
            r.meetings.map { PublishedEntry(text = it.organisation, value = it.subject, date = it.date, url = it.url, sources = source(it.url), origin = EntryOrigin.Meeting(it)) }
        }
        CriteriaTree.HATVP_OPINIONS -> register(candidate, RegisterKind.RECONVERSIONS) { r ->
            r.reconversions.map { PublishedEntry(text = it.activity, date = it.date, url = it.url, sources = source(it.url), origin = EntryOrigin.Reconversion(it)) }
        }
        CriteriaTree.CAMPAIGN_ACCOUNTS -> if (money.campaigns.isEmpty()) null else PendingResult(
            money.campaignsOf(candidate).map { a ->
                PublishedEntry(
                    text = a.election.label, amountCents = a.expenses?.cents, date = a.decision.date, url = a.decision.url,
                    sources = source(a.decision.url), origin = EntryOrigin.Campaign(a),
                )
            },
        )
        CriteriaTree.PARTY_LOANS -> if (money.partyMoney.isEmpty()) null else PendingResult(
            money.partyMoneyOf(candidate)?.let { m ->
                m.loans.map { PublishedEntry(text = it.lender, value = it.amount.toFrench(), amountCents = it.amount.cents, date = it.date, url = it.url, sources = source(it.url), origin = EntryOrigin.PartyLoan(it)) } +
                    m.flows.sortedByDescending { it.year }.map { PublishedEntry(text = it.party, value = it.net.toFrench(), amountCents = it.net.cents, year = it.year, url = it.url, sources = source(it.url), origin = EntryOrigin.Flow(it)) }
            }.orEmpty(),
        )
        CriteriaTree.ACTIVITY -> if (money.activities.isEmpty()) null else PendingResult(
            money.activitiesOf(candidate).flatMap { activity ->
                // Raw numbers of a period: not filtered by the period of the comparison (the period of the counts is said in the detail).
                activity.counts.map { PublishedEntry(text = it.kind.tagValue, value = it.count.toString(), url = it.url, sources = source(it.url, it.readOn), origin = EntryOrigin.Activity(it, activity)) }
            },
        )
        else -> null
    }

    /** The scales of the mandates the person holds today, by the identifier of the mandate (`depute`, `senateur`…). */
    private fun scale(candidate: ContentAddress, keep: (AllowanceKind) -> Boolean): PendingResult? {
        if (money.scales.isEmpty()) return null
        val mandates = voir.person(candidate)?.roles.orEmpty().mapNotNull { MANDATE_OF_ROLE[it] }.distinct()
        val items: List<AllowanceItem> = mandates.mapNotNull(money::scaleOf).flatMap { scale -> scale.items.filter { keep(it.kind) } }
        return PendingResult(
            items.map { item ->
                PublishedEntry(
                    text = item.label, value = item.amount.toFrench(), amountCents = item.amount.cents, state = EntryState.OFFICIAL_SCALE,
                    date = item.sourceDate.exactDay, detail = item.sourceDate.toFrench(), url = item.url,
                    sources = listOf(Source(SourceKind.OFFICIAL_TEXT, item.label, item.url, item.sourceDate.exactDay)), origin = EntryOrigin.Allowance(item),
                )
            },
        )
    }

    /** One heading of the latest declaration of interests: its lines, « Néant déclaré » when the person declared none. */
    private fun interests(candidate: ContentAddress, section: InterestSection, lines: (InterestsDeclaration) -> List<PublishedEntry>): PendingResult? {
        if (money.interests.isEmpty()) return null
        val latest = money.interestsOf(candidate).firstOrNull() ?: return PendingResult(emptyList())
        if (section in latest.declaredNone) return PendingResult(listOf(entry(latest, "", nothing = true)))
        return PendingResult(lines(latest))
    }

    private fun entry(d: InterestsDeclaration, text: String, value: String? = null, cents: Long? = null, nothing: Boolean = false) = PublishedEntry(
        text = text,
        value = value,
        amountCents = cents,
        state = when {
            nothing -> EntryState.NOTHING_DECLARED
            d.uncheckedByHatvp -> EntryState.NOT_CHECKED_BY_HATVP
            else -> EntryState.DECLARED_AMOUNT
        },
        date = d.declaration.updatedOn ?: d.declaration.filedOn,
        url = d.declaration.url,
        sources = source(d.declaration.url, d.declaration.updatedOn ?: d.declaration.filedOn),
    )

    /**
     * The declaration of assets: the totals by category of a declaration the HATVP published (the model refuses any
     * other); for a member of Parliament without one, « Consultable en préfecture ; la loi interdit sa diffusion »; for a
     * local elected person, « Non public ».
     */
    private fun assets(candidate: ContentAddress): PendingResult? {
        val latest = money.assetsOf(candidate).firstOrNull()
        if (latest != null) {
            val state = if (latest.uncheckedByHatvp) EntryState.NOT_CHECKED_BY_HATVP else EntryState.DECLARED_AMOUNT
            val date = latest.declaration.updatedOn ?: latest.declaration.filedOn
            return PendingResult(
                latest.totals.map { (category, amount) ->
                    PublishedEntry(
                        text = category.tagValue, value = amount.toFrench(), amountCents = amount.cents, state = state, date = date,
                        url = latest.declaration.url, sources = source(latest.declaration.url, date), origin = EntryOrigin.AssetTotal(category, amount),
                    )
                },
            )
        }
        val roles = voir.person(candidate)?.roles.orEmpty()
        return when {
            roles.any { it in PARLIAMENTARY_ROLES } -> PendingResult(listOf(PublishedEntry(text = "", state = EntryState.AT_PREFECTURE)))
            roles.any { it in LOCAL_ROLES } -> PendingResult(listOf(PublishedEntry(text = "", state = EntryState.NOT_PUBLIC)))
            money.assets.isEmpty() -> null
            else -> PendingResult(emptyList())
        }
    }

    /** A register of the person, with the day it was read: no line then means « Rien de déclaré au … ». */
    private fun register(candidate: ContentAddress, kind: RegisterKind, lines: (PersonRegister) -> List<PublishedEntry>): PendingResult? {
        if (money.registers.none { it.kind == kind }) return null
        val register = money.registerOf(candidate, kind) ?: return PendingResult(emptyList())
        return PendingResult(lines(register), readOn = register.read.readOn)
    }

    private fun source(url: String, date: org.politisationpopulairefrancaise.core.time.CivilDate? = null): List<Source> =
        listOf(Source(SourceKind.OFFICIAL_TEXT, hostOf(url), url, date))

    private fun hostOf(url: String): String = url.substringAfter("://").substringBefore('/').ifEmpty { url }

    private companion object {
        /** The identifier of the scale of each public role, as the ballots block writes it. */
        val MANDATE_OF_ROLE: Map<PublicRole, String> = mapOf(
            PublicRole.DEPUTY to "depute",
            PublicRole.SENATOR to "senateur",
            PublicRole.MEP to "depute-europeen",
            PublicRole.MINISTER to "ministre",
        )
        val PARLIAMENTARY_ROLES: Set<PublicRole> = setOf(PublicRole.DEPUTY, PublicRole.SENATOR, PublicRole.MEP)
        val LOCAL_ROLES: Set<PublicRole> = setOf(PublicRole.MAYOR, PublicRole.LOCAL_ELECTED)
    }
}
