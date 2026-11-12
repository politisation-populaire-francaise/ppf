package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * The tab « Argent et intérêts » (owner's request of 12 November 2026, contract section 10.7: « les salaires surtout,
 * très importants, et leurs actions […] ça permet de mettre en lumière sans le dire des conflits d'intérêts »).
 *
 * The same sheet for everyone, « néant » included, copied without any change, each line with its source, its date
 * and its state in words. What makes a conflict of interests visible is the completeness and the equal treatment,
 * never a word of PPF: no « conflit », no colour, nothing put forward, no automatic link with a vote.
 *
 * Never shown, whatever a source holds: the names of a spouse or of the family, an address, a bank or an account
 * number, the names of the collaborators (their number and the link to the official list suffice). The declaration
 * of assets of a member of Parliament or of a local elected representative is never shown, not even one figure: the
 * law forbids its publication (loi n° 2013-907, article 26 III).
 *
 * The formats belong to the ballots lot (`core/elections/argent/`, to come); the sheet reads them through
 * [CandidateMoneySource] meanwhile.
 */

/** The state of a line, in words, the same words for everyone (contract, section 10.7). */
enum class MoneyState {
    /** An official scale, the same for every holder of the mandate. */
    OFFICIAL_SCALE,

    /** An amount the person declared. */
    DECLARED,

    /** The person declared that there is nothing. */
    NOTHING_DECLARED,

    /** Published without any check of the HATVP (declarations of assets of the candidates). */
    NOT_CHECKED_BY_HATVP,

    /** Its publication is planned by law at a later day ([MoneyLine.date] is that day). */
    PUBLICATION_PLANNED,

    /** Not public: the law forbids its publication ([MoneyLine.value] then names where it can be consulted, if anywhere). */
    NOT_PUBLIC,
}

/**
 * One line of the tab: what it is ([label]), its value as the source writes it, its state, its date, its source.
 * [note] is a fixed sentence the line always carries (« ce n'est pas un salaire » for the means of the mandate).
 */
data class MoneyLine(
    val label: String,
    val value: String?,
    val state: MoneyState,
    val date: CivilDate?,
    val source: Source?,
    val note: String? = null,
)

/**
 * The incomes declared by activity and by year over five years (déclaration d'intérêts, loi n° 2013-907, article
 * 4): one row per activity, one column per year, the amounts as declared (net, before tax), a blank where nothing
 * is declared for that year.
 */
data class IncomeTable(
    val years: List<Int>,
    val rows: List<IncomeRow>,
    val date: CivilDate?,
    val source: Source?,
) {
    /** The latest year of the table. */
    val latestYear: Int? get() = years.maxOrNull()

    /** The amounts declared for [year], activity by activity, in the order of the declaration. */
    fun of(year: Int): List<Pair<String, String>> = rows.mapNotNull { row -> row.byYear[year]?.let { row.activity to it } }
}

data class IncomeRow(val activity: String, val byYear: Map<Int, String>)

/** A direct participation in a company, as declared: the company, the number of shares, the percentage when known, the value. */
data class Holding(
    val company: String,
    val shares: String?,
    val percent: String?,
    val value: String?,
    val date: CivilDate?,
    val source: Source?,
)

/** The sections of the tab, in this order for everyone. */
enum class MoneySection(val id: String) {
    REMUNERATION("remunerations"),
    INCOME("revenus-declares"),
    FUNCTIONS("fonctions-et-participations"),
    ASSETS("patrimoine"),
    INTEGRITY("integrite"),
    CAMPAIGNS("campagnes"),
}

/** Everything the tab shows for one person; an empty list is said empty, never filled in. */
data class CandidateMoney(
    /** The allowance of the current mandate and its official scale, the allowances of function and their cap, the means of the mandate. */
    val remuneration: List<MoneyLine>,
    /** Null when no declaration of interests is held. */
    val income: IncomeTable?,
    /** The managing and advisory functions declared. */
    val functions: List<MoneyLine>,
    val holdings: List<Holding>,
    /** The declaration of assets: a link and the totals by category (ministers, candidates), or where it is held and why it is not shown. */
    val assets: List<MoneyLine>,
    /** Withdrawals (« déports »), gifts and advantages received, declared meetings, opinions of the HATVP on a new occupation. */
    val integrity: List<MoneyLine>,
    /** Campaign accounts, loans, flows with the party. */
    val campaigns: List<MoneyLine>,
) {
    /** The allowance of the current mandate: the first line of the remunerations. */
    val currentAllowance: MoneyLine? get() = remuneration.firstOrNull()

    val isEmpty: Boolean get() = remuneration.isEmpty() && income == null && functions.isEmpty() && holdings.isEmpty() && assets.isEmpty() && integrity.isEmpty() && campaigns.isEmpty()

    companion object {
        val EMPTY = CandidateMoney(emptyList(), null, emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
    }
}

/** Where the sheet reads the money and the interests. The same source for every candidate. */
interface CandidateMoneySource {
    fun moneyOf(candidate: ContentAddress): CandidateMoney

    /** Nothing is integrated yet: every section says so, in the same words for everyone. */
    object None : CandidateMoneySource {
        override fun moneyOf(candidate: ContentAddress): CandidateMoney = CandidateMoney.EMPTY
    }
}

// ---------------------------------------------------------------------------------------------
// The activity at Parliament, the bodies and groups, the disciplinary sanctions (contract, section 10.7)

/** What the activity at Parliament counts, each kind with its published definition on the screen. */
enum class ActivityKind(val id: String) {
    BILLS("propositions-de-loi"),
    AMENDMENTS("amendements"),
    WRITTEN_QUESTIONS("questions-ecrites"),
    ORAL_QUESTIONS("questions-orales"),
    INTERVENTIONS("interventions"),
    REPORTS("rapports"),
}

/** One count of the activity: raw numbers only; for the amendments, [adopted] among those tabled. */
data class ActivityCount(val kind: ActivityKind, val count: Int, val adopted: Int? = null)

/** The activity of the person in one assembly over one mandate, as the open data of the assembly give it. */
data class ParliamentActivity(
    val chamber: String,
    val from: CivilDate?,
    val to: CivilDate?,
    val counts: List<ActivityCount>,
    val date: CivilDate?,
    val source: Source?,
)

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

/** Where the sheet reads the activity, the bodies and the sanctions. The same source for every candidate. */
interface CandidateParliamentSource {
    fun activityOf(candidate: ContentAddress): List<ParliamentActivity>
    fun bodiesOf(candidate: ContentAddress): List<ParliamentaryBody>
    fun sanctionsOf(candidate: ContentAddress): List<DisciplinarySanction>

    object None : CandidateParliamentSource {
        override fun activityOf(candidate: ContentAddress): List<ParliamentActivity> = emptyList()
        override fun bodiesOf(candidate: ContentAddress): List<ParliamentaryBody> = emptyList()
        override fun sanctionsOf(candidate: ContentAddress): List<DisciplinarySanction> = emptyList()
    }
}
