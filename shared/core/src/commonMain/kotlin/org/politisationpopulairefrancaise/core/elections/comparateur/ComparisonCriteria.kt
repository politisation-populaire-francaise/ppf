package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.Pacte
import org.politisationpopulairefrancaise.core.decider.PacteStatus
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * The tree of what the comparator of « Élections » can compare (docs/integration/elections.md, section 3):
 * families, then criteria, from the widest to the most precise. Every identifier is stable: it is what the
 * selection of the device keeps. The same tree for every candidate of a ballot (cahier des charges, 9.2).
 *
 * « Popularité » (owner's decision of 12 November 2026, D-252): the published polls, one by one, with their legal
 * mentions; never an average nor any aggregate, and nothing shown on the eve and on the day of the vote.
 */

/** The families, in the order the screens list them. */
enum class CriterionFamily(val id: String) {
    PROGRAMME("programme"),
    RESULTS("resultats"),
    PARLIAMENT_VOTES("votes"),
    WORDS_AND_ACTS("paroles-et-actes"),
    JUSTICE("justice"),
    PARTY("parti"),
    PACTE("constitution"),
    POPULARITY("popularite"),
    ;

    /**
     * Official figures only (results, votes): the one place where « Seulement les différences » is offered.
     * Everywhere else a difference would be an editorial reading.
     */
    val officialFigures: Boolean get() = this == RESULTS || this == PARLIAMENT_VOTES

    /**
     * Words and acts, justice: never a total, never a counter, never a figure set against another. Popularity:
     * each poll on its own, never added up nor averaged.
     */
    val neverCounted: Boolean get() = this == WORDS_AND_ACTS || this == JUSTICE || this == POPULARITY

    /** What it shows is dated: the period of the selection narrows it, the same for every candidate. */
    val dated: Boolean get() = this == PARLIAMENT_VOTES || this == WORDS_AND_ACTS || this == JUSTICE || this == POPULARITY

    companion object {
        fun fromId(id: String?): CriterionFamily? = entries.firstOrNull { it.id == id }
    }
}

/** What one criterion reads. */
enum class CriterionKind {
    PROGRAMME_THEME,
    RESULT_PRESIDENTIAL_FIRST_ROUND,
    RESULT_PRESIDENTIAL_SECOND_ROUND,
    RESULT_OTHER_ELECTIONS,
    OWN_VOTES,
    OWN_VOTES_AGAINST,
    PARTY_VOTES,
    PROMISES,
    CONTRADICTED_STATEMENTS,
    POSITION_CHANGES,
    WORDS_AND_VOTES,
    ONGOING_PROCEDURES,
    FINAL_CONVICTIONS,
    ACQUITTALS_AND_DISMISSALS,
    INTERESTS_DECLARATION,
    PARTY_FINANCING,
    PARTY_PUBLIC_AID,
    PARTY_SEATS,
    PACTE_MEASURE,
    POLLS_FIRST_ROUND,
    POLLS_SECOND_ROUND,
    POLLS_OTHER_HYPOTHESES,
}

/** The domains of the programme, from the owner's own words (« mesures sociales, économiques, environnementales »). */
enum class ProgrammeDomain(val id: String, private val themes: Set<String>) {
    SOCIAL("social", setOf("societe", "sante", "education", "travail", "logement", "culture", "services-publics")),
    ECONOMY("economie", setOf("pouvoir-d-achat", "fiscalite", "agriculture", "numerique")),
    ENVIRONMENT("environnement", setOf("environnement", "transports")),
    INSTITUTIONS("institutions", setOf("democratie", "justice")),
    OTHER("autres", emptySet()),
    ;

    companion object {
        /** The domain of a theme of the demands wall; a theme nobody listed goes to [OTHER], never dropped. */
        fun of(theme: String): ProgrammeDomain = entries.firstOrNull { theme in it.themes } ?: OTHER
    }
}

/**
 * One criterion: a stable [id], its family, and for the criteria made from the contents their [key] (the theme of
 * the programme, the measure of the Constitution Citoyenne et Démocratique) and the [label] the content gives.
 */
data class Criterion(
    val id: String,
    val family: CriterionFamily,
    val kind: CriterionKind,
    val key: String? = null,
    /** A title read from the signed content (a measure); null when the interface has its own words. */
    val label: String? = null,
    /** Programme only: the domain the theme is listed under. */
    val domain: ProgrammeDomain? = null,
)

/** One family with its criteria, in their order. */
data class FamilyNode(val family: CriterionFamily, val criteria: List<Criterion>) {
    val ids: Set<String> get() = criteria.mapTo(LinkedHashSet()) { it.id }

    /** Programme: the domains that have at least one theme, in their order. */
    val domains: List<ProgrammeDomain> get() = ProgrammeDomain.entries.filter { d -> criteria.any { it.domain == d } }

    fun inDomain(domain: ProgrammeDomain): List<Criterion> = criteria.filter { it.domain == domain }
}

/** The whole tree of one ballot: the same for every candidate. */
class CriteriaTree(val families: List<FamilyNode>) {
    private val byId: Map<String, Criterion> = families.flatMap { it.criteria }.associateBy { it.id }

    val all: List<Criterion> get() = families.flatMap { it.criteria }

    fun criterion(id: String): Criterion? = byId[id]

    fun node(family: CriterionFamily): FamilyNode? = families.firstOrNull { it.family == family }

    companion object {
        fun programmeId(theme: String): String = "${CriterionFamily.PROGRAMME.id}:$theme"
        fun pacteId(measure: String): String = "${CriterionFamily.PACTE.id}:$measure"

        const val RESULT_FIRST_ROUND: String = "resultats:presidentielle-1er-tour"
        const val RESULT_SECOND_ROUND: String = "resultats:presidentielle-2e-tour"
        const val RESULT_OTHER: String = "resultats:autres-scrutins"
        const val OWN_VOTES: String = "votes:ses-votes"
        const val OWN_VOTES_AGAINST: String = "votes:contre"
        const val PARTY_VOTES: String = "votes:elus-du-parti"
        const val PROMISES: String = "paroles-et-actes:promesses"
        const val CONTRADICTED: String = "paroles-et-actes:declarations-contredites"
        const val POSITION_CHANGES: String = "paroles-et-actes:changements-de-position"
        const val WORDS_AND_VOTES: String = "paroles-et-actes:paroles-et-votes"
        const val ONGOING_PROCEDURES: String = "justice:procedures-en-cours"
        const val FINAL_CONVICTIONS: String = "justice:condamnations-definitives"
        const val ACQUITTALS: String = "justice:relaxes-et-classements"
        const val INTERESTS: String = "justice:declaration-d-interets"
        const val PARTY_FINANCING: String = "parti:financement"
        const val PARTY_PUBLIC_AID: String = "parti:aide-publique"
        const val PARTY_SEATS: String = "parti:elus"
        const val POLLS_FIRST_ROUND: String = "popularite:intentions-1er-tour"
        const val POLLS_SECOND_ROUND: String = "popularite:intentions-2e-tour"
        const val POLLS_OTHER: String = "popularite:autres-hypotheses"

        /**
         * The tree of the ballot of [sheet]: the themes of the sheet for the programme (by domain, then in the order
         * of the sheet), the measures of [pacte] once it was sent, and the fixed criteria of the other families.
         */
        fun of(sheet: ComparatorSheet, pacte: Pacte?): CriteriaTree {
            fun fixed(id: String, family: CriterionFamily, kind: CriterionKind) = Criterion(id, family, kind)
            val programme = sheet.themes
                .map { Criterion(programmeId(it), CriterionFamily.PROGRAMME, CriterionKind.PROGRAMME_THEME, key = it, domain = ProgrammeDomain.of(it)) }
                .sortedBy { it.domain!!.ordinal }
            val measures = pacte?.takeIf { it.status != PacteStatus.PROPOSED }?.measures.orEmpty()
                .map { Criterion(pacteId(it.id), CriterionFamily.PACTE, CriterionKind.PACTE_MEASURE, key = it.id, label = it.title) }
            val families = listOf(
                FamilyNode(CriterionFamily.PROGRAMME, programme),
                FamilyNode(
                    CriterionFamily.RESULTS,
                    listOf(
                        fixed(RESULT_FIRST_ROUND, CriterionFamily.RESULTS, CriterionKind.RESULT_PRESIDENTIAL_FIRST_ROUND),
                        fixed(RESULT_SECOND_ROUND, CriterionFamily.RESULTS, CriterionKind.RESULT_PRESIDENTIAL_SECOND_ROUND),
                        fixed(RESULT_OTHER, CriterionFamily.RESULTS, CriterionKind.RESULT_OTHER_ELECTIONS),
                    ),
                ),
                FamilyNode(
                    CriterionFamily.PARLIAMENT_VOTES,
                    listOf(
                        fixed(OWN_VOTES, CriterionFamily.PARLIAMENT_VOTES, CriterionKind.OWN_VOTES),
                        fixed(OWN_VOTES_AGAINST, CriterionFamily.PARLIAMENT_VOTES, CriterionKind.OWN_VOTES_AGAINST),
                        fixed(PARTY_VOTES, CriterionFamily.PARLIAMENT_VOTES, CriterionKind.PARTY_VOTES),
                    ),
                ),
                FamilyNode(
                    CriterionFamily.WORDS_AND_ACTS,
                    listOf(
                        fixed(PROMISES, CriterionFamily.WORDS_AND_ACTS, CriterionKind.PROMISES),
                        fixed(CONTRADICTED, CriterionFamily.WORDS_AND_ACTS, CriterionKind.CONTRADICTED_STATEMENTS),
                        fixed(POSITION_CHANGES, CriterionFamily.WORDS_AND_ACTS, CriterionKind.POSITION_CHANGES),
                        fixed(WORDS_AND_VOTES, CriterionFamily.WORDS_AND_ACTS, CriterionKind.WORDS_AND_VOTES),
                    ),
                ),
                FamilyNode(
                    CriterionFamily.JUSTICE,
                    listOf(
                        fixed(ONGOING_PROCEDURES, CriterionFamily.JUSTICE, CriterionKind.ONGOING_PROCEDURES),
                        fixed(FINAL_CONVICTIONS, CriterionFamily.JUSTICE, CriterionKind.FINAL_CONVICTIONS),
                        fixed(ACQUITTALS, CriterionFamily.JUSTICE, CriterionKind.ACQUITTALS_AND_DISMISSALS),
                        fixed(INTERESTS, CriterionFamily.JUSTICE, CriterionKind.INTERESTS_DECLARATION),
                    ),
                ),
                FamilyNode(
                    CriterionFamily.PARTY,
                    listOf(
                        fixed(PARTY_FINANCING, CriterionFamily.PARTY, CriterionKind.PARTY_FINANCING),
                        fixed(PARTY_PUBLIC_AID, CriterionFamily.PARTY, CriterionKind.PARTY_PUBLIC_AID),
                        fixed(PARTY_SEATS, CriterionFamily.PARTY, CriterionKind.PARTY_SEATS),
                    ),
                ),
                FamilyNode(CriterionFamily.PACTE, measures),
                FamilyNode(
                    CriterionFamily.POPULARITY,
                    listOf(
                        fixed(POLLS_FIRST_ROUND, CriterionFamily.POPULARITY, CriterionKind.POLLS_FIRST_ROUND),
                        fixed(POLLS_SECOND_ROUND, CriterionFamily.POPULARITY, CriterionKind.POLLS_SECOND_ROUND),
                        fixed(POLLS_OTHER, CriterionFamily.POPULARITY, CriterionKind.POLLS_OTHER_HYPOTHESES),
                    ),
                ),
            )
            // A family without any criterion (no pact sent for this ballot) has no line at all.
            return CriteriaTree(families.filter { it.criteria.isNotEmpty() })
        }
    }
}

/** The period of what is dated, the same for every candidate: one year, five, ten, or everything. */
enum class ComparisonPeriod(val id: String, val years: Int?) {
    ONE_YEAR("1-an", 1),
    FIVE_YEARS("5-ans", 5),
    TEN_YEARS("10-ans", 10),
    ALL("tout", null),
    ;

    /** The first day counted on [today]; null for everything. A 29 February falls back on the 28. */
    fun since(today: CivilDate): CivilDate? {
        val n = years ?: return null
        return CivilDate.parseIso(CivilDate(today.year - n, today.month, today.day).toIso())
            ?: CivilDate(today.year - n, today.month, today.day - 1)
    }

    fun covers(date: CivilDate, today: CivilDate): Boolean = since(today)?.let { date >= it } ?: true

    companion object {
        fun fromId(id: String?): ComparisonPeriod? = entries.firstOrNull { it.id == id }
    }
}
