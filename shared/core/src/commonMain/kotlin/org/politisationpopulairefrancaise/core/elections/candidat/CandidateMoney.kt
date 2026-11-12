package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.argent.AllowanceScale
import org.politisationpopulairefrancaise.core.elections.argent.AssetDeclaration
import org.politisationpopulairefrancaise.core.elections.argent.CampaignAccounts
import org.politisationpopulairefrancaise.core.elections.argent.DeclarantQuality
import org.politisationpopulairefrancaise.core.elections.argent.InterestsDeclaration
import org.politisationpopulairefrancaise.core.elections.argent.MoneyCatalog
import org.politisationpopulairefrancaise.core.elections.argent.PartyMoney
import org.politisationpopulairefrancaise.core.elections.argent.PersonRegister
import org.politisationpopulairefrancaise.core.elections.argent.RegisterKind
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.PublicPerson
import org.politisationpopulairefrancaise.core.voir.PublicRole
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * The tab « Argent et intérêts » (owner's request of 12 November 2026, contract section 10.7: « les salaires surtout,
 * très importants, et leurs actions […] ça permet de mettre en lumière sans le dire des conflits d'intérêts »).
 *
 * What the tab shows is read from the catalog of the ballots lot (`core/elections/argent/`): the official scale of
 * the current mandate, the latest declaration of interests, the declaration of assets when the law publishes it,
 * the registers (withdrawals, gifts and advantages, declared meetings, opinions on a new occupation), the campaign
 * accounts, the loans and flows with the party. The sheet only chooses which of them belong to the person; it adds,
 * removes and qualifies nothing. Completeness and equal treatment do the work: no « conflit », no colour, nothing put
 * forward, no automatic link with a vote. The activity of the spouse, read by the ballots lot, is not shown: its form
 * waits for the owner's decision (contract, section 10.7).
 *
 * Never shown: the names of a spouse or of the family, an address, a bank or an account number, the names of the
 * collaborators; the declaration of assets of a member of Parliament or of a local elected representative (loi
 * n° 2013-907, article 26 III), not even one figure.
 */

/** The sections of the tab, in this order for everyone. */
enum class MoneySection(val id: String) {
    REMUNERATION("remunerations"),
    INCOME("revenus-declares"),
    FUNCTIONS("fonctions-et-participations"),
    ASSETS("patrimoine"),
    INTEGRITY("integrite"),
    CAMPAIGNS("campagnes"),
}

/** Where the declaration of assets of the person stands: published, held at the prefecture, or neither. */
sealed interface AssetsStatus {
    /** Published by the HATVP (ministers, presidential candidates): its link and its totals by category. */
    data class Published(val declaration: AssetDeclaration) : AssetsStatus

    /** A member of Parliament: it can be consulted at the prefecture, and the law forbids spreading it. */
    data object AtThePrefecture : AssetsStatus

    /** A presidential candidate whose declaration is not published yet: the day the law sets, at the latest. */
    data class Planned(val latest: CivilDate) : AssetsStatus

    /** Nothing public, nothing announced. */
    data object None : AssetsStatus
}

/** Everything the tab shows for one person; an empty part is said empty, never filled in. */
data class CandidateMoney(
    /** The official scale of the current mandate, the same for every holder of it. */
    val scale: AllowanceScale?,
    /** The latest declaration of interests published by the HATVP. */
    val interests: InterestsDeclaration?,
    val assets: AssetsStatus,
    /** One per register, in the order of the kinds; null where the register was not read for this person. */
    val registers: Map<RegisterKind, PersonRegister?>,
    /** The campaign accounts, the latest decision first. */
    val campaigns: List<CampaignAccounts>,
    val partyMoney: PartyMoney?,
) {
    /** The latest year of the declared incomes, for the widget. */
    val latestIncomeYear: Int? get() = interests?.incomes?.maxOfOrNull { it.year }

    val isEmpty: Boolean
        get() = scale == null && interests == null && assets == AssetsStatus.None && registers.values.all { it == null } && campaigns.isEmpty() && partyMoney == null

    companion object {
        val EMPTY = CandidateMoney(null, null, AssetsStatus.None, RegisterKind.entries.associateWith { null }, emptyList(), null)

        /**
         * The day the declarations of assets of the presidential candidates of 2027 are published at the latest:
         * fifteen days before the first round (contract, section 10.7, read on hatvp.fr on 12 November 2026).
         */
        val PRESIDENTIAL_ASSETS_2027: CivilDate = CivilDate(2027, 4, 3)

        /**
         * Picks what belongs to [person] in [catalog]. The scale is the one of the mandate the person holds today, by
         * their roles in « Voir » (`depute`, `senateur`, `depute-europeen`, `ministre`); [candidateForPresidency] says
         * whether the person is a declared candidate to the presidential election (their assets are then announced).
         */
        fun of(person: PublicPerson, catalog: MoneyCatalog, candidateForPresidency: Boolean, today: CivilDate): CandidateMoney {
            val address = person.address
            val scale = MANDATES.firstNotNullOfOrNull { (role, id) -> if (role in person.roles) catalog.scaleOf(id) else null }
            val interests = catalog.interestsOf(address).firstOrNull()
            val published = catalog.assetsOf(address).firstOrNull()
            val parliamentary = person.roles.any { it == PublicRole.DEPUTY || it == PublicRole.SENATOR || it == PublicRole.MEP } ||
                interests?.quality == DeclarantQuality.MEMBER_OF_PARLIAMENT || interests?.quality == DeclarantQuality.MEMBER_OF_EUROPEAN_PARLIAMENT
            val assets = when {
                published != null -> AssetsStatus.Published(published)
                candidateForPresidency && today <= PRESIDENTIAL_ASSETS_2027 -> AssetsStatus.Planned(PRESIDENTIAL_ASSETS_2027)
                parliamentary -> AssetsStatus.AtThePrefecture
                else -> AssetsStatus.None
            }
            return CandidateMoney(
                scale = scale,
                interests = interests,
                assets = assets,
                registers = RegisterKind.entries.associateWith { catalog.registerOf(address, it) },
                campaigns = catalog.campaignsOf(address),
                partyMoney = catalog.partyMoneyOf(address),
            )
        }

        private val MANDATES: List<Pair<PublicRole, String>> = listOf(
            PublicRole.MINISTER to "ministre",
            PublicRole.DEPUTY to "depute",
            PublicRole.SENATOR to "senateur",
            PublicRole.MEP to "depute-europeen",
        )
    }
}

// ---------------------------------------------------------------------------------------------
// The bodies and groups, the disciplinary sanctions (contract, section 10.7): still read through a provisional source

/** The bodies a member of Parliament sits in besides the assembly, and the groups they join. */
enum class BodyKind { EXTRA_PARLIAMENTARY, FRIENDSHIP_GROUP, STUDY_GROUP }

data class ParliamentaryBody(
    val kind: BodyKind,
    val name: String,
    /** The role held there (« membre », « présidente »), as the source writes it. */
    val role: String?,
    val from: PartialDate?,
    val to: PartialDate?,
    val source: Source?,
)

/** A disciplinary sanction pronounced by an assembly, in its official words (Règlement de l'Assemblée nationale, articles 70 to 73). */
data class DisciplinarySanction(
    val date: CivilDate,
    val chamber: String,
    /** The sanction as the official record names it (« rappel à l'ordre avec inscription au procès-verbal »). */
    val sanction: String,
    /** The ground as the official record gives it. */
    val ground: String?,
    val source: Source?,
)

/** Where the sheet reads the bodies and the sanctions until their formats exist. The same source for every candidate. */
interface CandidateParliamentSource {
    fun bodiesOf(candidate: ContentAddress): List<ParliamentaryBody>
    fun sanctionsOf(candidate: ContentAddress): List<DisciplinarySanction>

    object None : CandidateParliamentSource {
        override fun bodiesOf(candidate: ContentAddress): List<ParliamentaryBody> = emptyList()
        override fun sanctionsOf(candidate: ContentAddress): List<DisciplinarySanction> = emptyList()
    }
}
