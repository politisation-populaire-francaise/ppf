package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.Pacte
import org.politisationpopulairefrancaise.core.decider.PacteStatus
import org.politisationpopulairefrancaise.core.elections.justice.JusticeDomain
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.PromiseStatus

/*
 * The tree of what the comparator of « Élections » can compare (docs/integration/elections.md, section 3, and
 * docs/integration/elections-criteres.md): families, then criteria, then the precisions of a criterion, from the
 * widest to the most precise. Every identifier is stable: it is what the selection of the device keeps. The same
 * tree for every candidate of a ballot (cahier des charges, 9.2).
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

    /** Section 10.7 of the contract: copied without any change from the declarations and the official sources. */
    MONEY("argent-et-interets"),
    PARTY("parti"),
    CAREER("parcours"),
    PACTE("constitution"),
    CANDIDACY("candidature"),
    POPULARITY("popularite"),
    ;

    /**
     * Official figures only (results, votes, the official amounts of money, the sponsorships): the only places where
     * « Seulement les différences » is offered, and only on the lines that carry such a figure. Everywhere else a
     * difference would be an editorial reading.
     */
    val officialFigures: Boolean get() = this == RESULTS || this == PARLIAMENT_VOTES || this == MONEY || this == CANDIDACY

    /**
     * Words and acts: never a total, never a counter, never a figure set against another. Popularity: each poll on
     * its own line; the average the ballots block computes is shown apart, under its own words. Justice is counted
     * since the owner's decision of 12 November 2026 (contract, section 10.6): the same way for everyone, never sorted.
     */
    val neverCounted: Boolean get() = this == WORDS_AND_ACTS || this == POPULARITY

    /** What it shows is dated: the period of the selection narrows it, the same for every candidate. */
    val dated: Boolean get() = this == PARLIAMENT_VOTES || this == WORDS_AND_ACTS || this == JUSTICE || this == MONEY || this == CAREER || this == POPULARITY

    companion object {
        fun fromId(id: String?): CriterionFamily? = entries.firstOrNull { it.id == id }
    }
}

/** What one criterion reads. */
enum class CriterionKind {
    PROGRAMME_THEME,

    /** A precision of a theme; [Criterion.key] is `theme/sub-theme`. */
    PROGRAMME_SUBTHEME,
    RESULT_PRESIDENTIAL_FIRST_ROUND,
    RESULT_PRESIDENTIAL_SECOND_ROUND,
    RESULT_OTHER_ELECTIONS,
    OWN_VOTES,
    OWN_VOTES_AGAINST,
    OWN_VOTES_FOR,
    OWN_VOTES_ABSTENTION,
    OWN_VOTES_NOT_VOTING,

    /** The person's votes in one assembly; [Criterion.key] is `an`, `senat` or `pe`. */
    OWN_VOTES_IN_CHAMBER,

    /** The person's votes in one official category of ballots; [Criterion.key] is the code of the source (`SPS`, `MOC`, `SPO`). */
    OWN_VOTES_OF_KIND,

    /** The share of the public ballots where the person voted, with the raw numbers and its definition (D-065). */
    PARTICIPATION,

    /** In person, by delegation, not voting, without vote, over the major ballots (VO-35). */
    PRESENCE_AND_DELEGATIONS,

    /** Bills, amendments tabled and adopted, questions, speeches, reports: raw numbers with their definition. */
    PARLIAMENT_ACTIVITY,
    PARTY_VOTES,
    PROMISES,

    /** The promises of one status; [Criterion.key] is the tag value of the status. */
    PROMISES_OF_STATUS,
    CONTRADICTED_STATEMENTS,
    PUBLIC_STATEMENTS,
    POSITION_CHANGES,
    WORDS_AND_VOTES,
    ONGOING_PROCEDURES,
    FINAL_CONVICTIONS,
    ACQUITTALS_AND_DISMISSALS,

    /** The cases at one stage of their procedure; [Criterion.key] is the tag value of the stage. */
    CASES_AT_STAGE,

    /** Every case and accusation in some domains; [Criterion.key] lists the ids of the domains, separated by `+`. */
    CASES_IN_DOMAINS,
    PUBLIC_ACCUSATIONS,
    DISCIPLINARY_SANCTIONS,
    MANDATE_ALLOWANCE,
    FUNCTION_ALLOWANCES,
    MANDATE_MEANS,
    DECLARED_INCOME,
    DIRECTORSHIPS,
    SHAREHOLDINGS,
    RECUSALS,
    SPOUSE_ACTIVITY,
    GIFTS,
    DECLARED_MEETINGS,
    HATVP_OPINIONS,
    PARTY_LOANS,
    PARLIAMENTARY_RESERVE,
    MANAGEMENT_MANDATE,
    EXTRA_PARLIAMENTARY_BODIES,
    FRIENDSHIP_GROUPS,
    CANDIDACY_DECLARATION,
    OFFICIAL_LIST,
    ENDORSEMENTS,
    SPONSORSHIPS,
    CAMPAIGN_TEAM,
    INTERESTS_DECLARATION,
    ASSETS_DECLARATION,
    LOBBYING,
    PUBLIC_MONEY,
    CAMPAIGN_ACCOUNTS,
    PARTY_CURRENT,
    PARTY_ROLE,
    PARTY_HISTORY,
    PARTY_FINANCING,
    PARTY_PUBLIC_AID,
    PARTY_ACCOUNTS,
    PARTY_SEATS,
    PARTY_EUROPEAN,
    PARTY_PROMISES,
    PARTY_CASES,
    CURRENT_FUNCTION,
    CURRENT_MANDATES,
    PAST_MANDATES,
    PACTE_MEASURE,
    POLLS_FIRST_ROUND,
    POLLS_SECOND_ROUND,
    POLLS_OTHER_HYPOTHESES,

    /** The barometers of popularity or of confidence, one by one, never averaged. */
    POLLS_POPULARITY,
}

/**
 * One criterion: a stable [id], its family, and for the criteria made from the contents or the catalogs their
 * [key] (the theme of the programme, the measure of the Constitution Citoyenne et Démocratique, a stage…) and the
 * [label] the content or the catalog gives. A precision names the criterion it narrows ([parent]).
 */
data class Criterion(
    val id: String,
    val family: CriterionFamily,
    val kind: CriterionKind,
    val key: String? = null,
    /** Words read from the signed content (a measure) or from the catalog (a theme); null when the interface has its own. */
    val label: String? = null,
    /** Programme only: the domain the theme is listed under. */
    val domain: ProgrammeDomain? = null,
    /** The criterion this one makes more precise; null for a criterion of the family itself. */
    val parent: String? = null,
)

/**
 * One family with its criteria, in their order, and the precisions of those that have some. Ticking the family
 * ticks its criteria; a precision is ticked on its own, by unfolding its criterion: it narrows the reading, it is
 * not one more thing added by default.
 */
data class FamilyNode(val family: CriterionFamily, val criteria: List<Criterion>, val precisions: Map<String, List<Criterion>> = emptyMap()) {
    /** What ticking the family ticks: its criteria, never their precisions. */
    val ids: Set<String> get() = criteria.mapTo(LinkedHashSet()) { it.id }

    fun precisionsOf(criterion: String): List<Criterion> = precisions[criterion].orEmpty()

    /** Every line of the family in the order of the screens: each criterion, then its precisions. */
    val all: List<Criterion> get() = criteria.flatMap { listOf(it) + precisionsOf(it.id) }

    /** Programme: the domains that have at least one theme, in their order. */
    val domains: List<ProgrammeDomain> get() = ProgrammeDomain.entries.filter { d -> criteria.any { it.domain == d } }

    fun inDomain(domain: ProgrammeDomain): List<Criterion> = criteria.filter { it.domain == domain }
}

/** The whole tree of one ballot: the same for every candidate. */
class CriteriaTree(val families: List<FamilyNode>) {
    /** Every criterion and precision, in the order of the screens. */
    val all: List<Criterion> = families.flatMap { it.all }

    private val byId: Map<String, Criterion> = all.associateBy { it.id }

    fun criterion(id: String): Criterion? = byId[id]

    fun node(family: CriterionFamily): FamilyNode? = families.firstOrNull { it.family == family }

    companion object {
        fun programmeId(theme: String): String = "${CriterionFamily.PROGRAMME.id}:$theme"
        fun programmeId(theme: String, subTheme: String): String = "${CriterionFamily.PROGRAMME.id}:$theme:$subTheme"
        fun pacteId(measure: String): String = "${CriterionFamily.PACTE.id}:$measure"
        fun promisesId(status: PromiseStatus): String = "$PROMISES:${status.tagValue}"
        fun stageId(stage: ProcedureStage): String = "justice:etape:${stage.tagValue}"
        fun chamberVotesId(chamber: String): String = "$OWN_VOTES:$chamber"
        fun kindVotesId(kind: String): String = "$OWN_VOTES:type:${kind.lowercase()}"

        const val RESULT_FIRST_ROUND: String = "resultats:presidentielle-1er-tour"
        const val RESULT_SECOND_ROUND: String = "resultats:presidentielle-2e-tour"
        const val RESULT_OTHER: String = "resultats:autres-scrutins"
        const val OWN_VOTES: String = "votes:ses-votes"
        const val OWN_VOTES_AGAINST: String = "votes:contre"
        const val OWN_VOTES_FOR: String = "votes:ses-votes:pour"
        const val OWN_VOTES_ABSTENTION: String = "votes:ses-votes:abstention"
        const val OWN_VOTES_NOT_VOTING: String = "votes:ses-votes:non-votant"
        const val PARTICIPATION: String = "votes:participation"
        const val PRESENCE: String = "votes:presence-et-delegations"
        const val PARTY_VOTES: String = "votes:elus-du-parti"
        const val PROMISES: String = "paroles-et-actes:promesses"
        const val CONTRADICTED: String = "paroles-et-actes:declarations-contredites"
        const val PUBLIC_STATEMENTS: String = "paroles-et-actes:prises-de-position"
        const val POSITION_CHANGES: String = "paroles-et-actes:changements-de-position"
        const val WORDS_AND_VOTES: String = "paroles-et-actes:paroles-et-votes"
        const val VIOLENCE: String = "justice:violences-et-vss"
        const val PROBITY: String = "justice:probite-et-argent-public"
        const val FUNCTIONS: String = "justice:exercice-des-fonctions"
        const val OTHER_OFFENCES: String = "justice:autres-infractions"
        const val PUBLIC_ACCUSATIONS: String = "justice:accusations-publiques"
        fun domainId(domain: JusticeDomain): String = "justice:domaine:${domain.tagValue}"
        const val ONGOING_PROCEDURES: String = "justice:procedures-en-cours"
        const val FINAL_CONVICTIONS: String = "justice:condamnations-definitives"
        const val ACQUITTALS: String = "justice:relaxes-et-classements"
        const val SANCTIONS: String = "justice:sanctions-disciplinaires"
        const val MANDATE_ALLOWANCE: String = "argent:indemnite-du-mandat"
        const val FUNCTION_ALLOWANCES: String = "argent:indemnites-de-fonction-et-cumul"
        const val MANDATE_MEANS: String = "argent:moyens-du-mandat"
        const val DECLARED_INCOME: String = "argent:revenus-declares"
        const val DIRECTORSHIPS: String = "argent:fonctions-dirigeantes-et-conseil"
        const val SHAREHOLDINGS: String = "argent:participations"
        const val RECUSALS: String = "argent:deports"
        const val ASSETS: String = "argent:declaration-de-patrimoine"
        const val SPOUSE_ACTIVITY: String = "argent:activite-du-conjoint"
        const val GIFTS: String = "argent:dons-avantages-invitations"
        const val DECLARED_MEETINGS: String = "argent:reunions-declarees"
        const val HATVP_OPINIONS: String = "argent:avis-hatvp-reconversions"
        const val CAMPAIGN_ACCOUNTS: String = "argent:comptes-de-campagne"
        const val PARTY_LOANS: String = "argent:prets-et-flux-avec-le-parti"
        const val PARLIAMENTARY_RESERVE: String = "argent:reserve-parlementaire"
        const val MANAGEMENT_MANDATE: String = "argent:mandat-de-gestion"
        const val INTERESTS: String = "argent:declaration-d-interets"
        const val LOBBYING: String = "argent:representants-d-interets"
        const val PUBLIC_MONEY: String = "argent:argent-public"
        const val ACTIVITY: String = "votes:activite-au-parlement"
        const val EXTRA_PARLIAMENTARY: String = "parcours:organismes-extra-parlementaires"
        const val FRIENDSHIP_GROUPS: String = "parcours:groupes-d-amitie-et-d-etudes"
        const val CANDIDACY_DECLARATION: String = "candidature:declaration"
        const val OFFICIAL_LIST: String = "candidature:liste-officielle"
        const val ENDORSEMENTS: String = "candidature:soutiens-et-investiture"
        const val SPONSORSHIPS: String = "candidature:parrainages"
        const val CAMPAIGN_TEAM: String = "candidature:equipe-de-campagne"
        const val PARTY_CURRENT: String = "parti:actuel"
        const val PARTY_ROLE: String = "parti:fonction"
        const val PARTY_HISTORY: String = "parti:partis-successifs"
        const val PARTY_FINANCING: String = "parti:financement"
        const val PARTY_PUBLIC_AID: String = "parti:aide-publique"
        const val PARTY_ACCOUNTS: String = "parti:comptes"
        const val PARTY_SEATS: String = "parti:elus"
        const val PARTY_EUROPEAN: String = "parti:europe"
        const val PARTY_PROMISES: String = "parti:promesses"
        const val PARTY_CASES: String = "parti:procedures"
        const val CURRENT_FUNCTION: String = "parcours:fonction-actuelle"
        const val CURRENT_MANDATES: String = "parcours:mandats-en-cours"
        const val PAST_MANDATES: String = "parcours:mandats-passes"
        const val POLLS_FIRST_ROUND: String = "popularite:intentions-1er-tour"
        const val POLLS_SECOND_ROUND: String = "popularite:intentions-2e-tour"
        const val POLLS_OTHER: String = "popularite:autres-hypotheses"
        const val POLLS_POPULARITY: String = "popularite:cote"

        /** The assemblies, by the short code of the open data. */
        val CHAMBERS: List<String> = listOf("an", "senat", "pe")

        /** The official categories of the public ballots of the Assemblée nationale: solemn, motion of censure, ordinary. */
        val BALLOT_KINDS: List<String> = listOf("SPS", "MOC", "SPO")

        /** The stages of a procedure that is still going on, in their order. */
        val ONGOING_STAGES: List<ProcedureStage> =
            listOf(ProcedureStage.INVESTIGATION, ProcedureStage.INDICTMENT, ProcedureStage.TRIAL, ProcedureStage.FIRST_INSTANCE_CONVICTION, ProcedureStage.APPEAL)

        /** The ends without a conviction. */
        val CLOSED_STAGES: List<ProcedureStage> = listOf(ProcedureStage.ACQUITTAL, ProcedureStage.DISMISSAL, ProcedureStage.NO_FURTHER_ACTION)

        /**
         * The tree of the ballot of [sheet]: every theme of [catalog] for the programme (by domain), plus the themes
         * of the sheet the catalog does not know (never dropped), each with its sub-themes as precisions; the
         * measures of [pacte] once it was sent; and the fixed criteria of the other families.
         */
        fun of(sheet: ComparatorSheet, pacte: Pacte?, catalog: ProgrammeCatalog = ProgrammeCatalog.DEFAULT): CriteriaTree {
            fun fixed(id: String, family: CriterionFamily, kind: CriterionKind, key: String? = null, parent: String? = null) =
                Criterion(id, family, kind, key = key, parent = parent)

            val unknown = sheet.themes.filter { catalog.theme(it) == null }.map { ProgrammeTheme(it, ProgrammeDomain.OTHER, it, emptyList()) }
            val themes = catalog.ordered + unknown
            val programme = themes.map { theme ->
                // The words of a theme the catalog does not know are left to the interface (the labels of the wall).
                Criterion(programmeId(theme.id), CriterionFamily.PROGRAMME, CriterionKind.PROGRAMME_THEME, key = theme.id, label = theme.label.takeIf { catalog.theme(theme.id) != null }, domain = theme.domain)
            }
            val subThemes = themes.filter { it.subThemes.isNotEmpty() }.associate { theme ->
                programmeId(theme.id) to theme.subThemes.map { sub ->
                    Criterion(programmeId(theme.id, sub.id), CriterionFamily.PROGRAMME, CriterionKind.PROGRAMME_SUBTHEME, key = "${theme.id}/${sub.id}", label = sub.label, domain = theme.domain, parent = programmeId(theme.id))
                }
            }
            val measures = pacte?.takeIf { it.status != PacteStatus.PROPOSED }?.measures.orEmpty()
                .map { Criterion(pacteId(it.id), CriterionFamily.PACTE, CriterionKind.PACTE_MEASURE, key = it.id, label = it.title) }
            val votes = CriterionFamily.PARLIAMENT_VOTES
            val words = CriterionFamily.WORDS_AND_ACTS
            val justice = CriterionFamily.JUSTICE
            val party = CriterionFamily.PARTY
            val career = CriterionFamily.CAREER
            val money = CriterionFamily.MONEY
            val candidacy = CriterionFamily.CANDIDACY
            val families = listOf(
                FamilyNode(CriterionFamily.PROGRAMME, programme, subThemes),
                FamilyNode(
                    CriterionFamily.RESULTS,
                    listOf(
                        fixed(RESULT_FIRST_ROUND, CriterionFamily.RESULTS, CriterionKind.RESULT_PRESIDENTIAL_FIRST_ROUND),
                        fixed(RESULT_SECOND_ROUND, CriterionFamily.RESULTS, CriterionKind.RESULT_PRESIDENTIAL_SECOND_ROUND),
                        fixed(RESULT_OTHER, CriterionFamily.RESULTS, CriterionKind.RESULT_OTHER_ELECTIONS),
                    ),
                ),
                FamilyNode(
                    votes,
                    listOf(
                        fixed(OWN_VOTES, votes, CriterionKind.OWN_VOTES),
                        fixed(OWN_VOTES_AGAINST, votes, CriterionKind.OWN_VOTES_AGAINST),
                        fixed(PARTICIPATION, votes, CriterionKind.PARTICIPATION),
                        fixed(PRESENCE, votes, CriterionKind.PRESENCE_AND_DELEGATIONS),
                        fixed(ACTIVITY, votes, CriterionKind.PARLIAMENT_ACTIVITY),
                        fixed(PARTY_VOTES, votes, CriterionKind.PARTY_VOTES),
                    ),
                    mapOf(
                        OWN_VOTES to listOf(
                            fixed(OWN_VOTES_FOR, votes, CriterionKind.OWN_VOTES_FOR, parent = OWN_VOTES),
                            fixed(OWN_VOTES_ABSTENTION, votes, CriterionKind.OWN_VOTES_ABSTENTION, parent = OWN_VOTES),
                            fixed(OWN_VOTES_NOT_VOTING, votes, CriterionKind.OWN_VOTES_NOT_VOTING, parent = OWN_VOTES),
                        ) + CHAMBERS.map { fixed(chamberVotesId(it), votes, CriterionKind.OWN_VOTES_IN_CHAMBER, key = it, parent = OWN_VOTES) } +
                            BALLOT_KINDS.map { fixed(kindVotesId(it), votes, CriterionKind.OWN_VOTES_OF_KIND, key = it, parent = OWN_VOTES) },
                    ),
                ),
                FamilyNode(
                    words,
                    listOf(
                        fixed(PROMISES, words, CriterionKind.PROMISES),
                        fixed(CONTRADICTED, words, CriterionKind.CONTRADICTED_STATEMENTS),
                        fixed(PUBLIC_STATEMENTS, words, CriterionKind.PUBLIC_STATEMENTS),
                        fixed(POSITION_CHANGES, words, CriterionKind.POSITION_CHANGES),
                        fixed(WORDS_AND_VOTES, words, CriterionKind.WORDS_AND_VOTES),
                    ),
                    mapOf(PROMISES to PromiseStatus.entries.map { fixed(promisesId(it), words, CriterionKind.PROMISES_OF_STATUS, key = it.tagValue, parent = PROMISES) }),
                ),
                FamilyNode(
                    justice,
                    listOf(
                        // Put forward first (owner's decision, section 10.6), then the other domains, then by stage.
                        fixed(VIOLENCE, justice, CriterionKind.CASES_IN_DOMAINS, key = "${JusticeDomain.VIOLENCE.tagValue}+${JusticeDomain.SEXUAL_VIOLENCE.tagValue}"),
                        fixed(PROBITY, justice, CriterionKind.CASES_IN_DOMAINS, key = JusticeDomain.PROBITY.tagValue),
                        fixed(FUNCTIONS, justice, CriterionKind.CASES_IN_DOMAINS, key = JusticeDomain.DUTIES.tagValue),
                        fixed(OTHER_OFFENCES, justice, CriterionKind.CASES_IN_DOMAINS, key = JusticeDomain.OTHER.tagValue),
                        fixed(ONGOING_PROCEDURES, justice, CriterionKind.ONGOING_PROCEDURES),
                        fixed(FINAL_CONVICTIONS, justice, CriterionKind.FINAL_CONVICTIONS),
                        fixed(ACQUITTALS, justice, CriterionKind.ACQUITTALS_AND_DISMISSALS),
                        fixed(PUBLIC_ACCUSATIONS, justice, CriterionKind.PUBLIC_ACCUSATIONS),
                        fixed(SANCTIONS, justice, CriterionKind.DISCIPLINARY_SANCTIONS),
                    ),
                    mapOf(
                        VIOLENCE to listOf(JusticeDomain.VIOLENCE, JusticeDomain.SEXUAL_VIOLENCE).map { fixed(domainId(it), justice, CriterionKind.CASES_IN_DOMAINS, key = it.tagValue, parent = VIOLENCE) },
                        ONGOING_PROCEDURES to ONGOING_STAGES.map { fixed(stageId(it), justice, CriterionKind.CASES_AT_STAGE, key = it.tagValue, parent = ONGOING_PROCEDURES) },
                        ACQUITTALS to CLOSED_STAGES.map { fixed(stageId(it), justice, CriterionKind.CASES_AT_STAGE, key = it.tagValue, parent = ACQUITTALS) },
                    ),
                ),
                FamilyNode(
                    money,
                    listOf(
                        fixed(MANDATE_ALLOWANCE, money, CriterionKind.MANDATE_ALLOWANCE),
                        fixed(FUNCTION_ALLOWANCES, money, CriterionKind.FUNCTION_ALLOWANCES),
                        fixed(MANDATE_MEANS, money, CriterionKind.MANDATE_MEANS),
                        fixed(DECLARED_INCOME, money, CriterionKind.DECLARED_INCOME),
                        fixed(DIRECTORSHIPS, money, CriterionKind.DIRECTORSHIPS),
                        // Side by side: the shares declared, then the recusals declared.
                        fixed(SHAREHOLDINGS, money, CriterionKind.SHAREHOLDINGS),
                        fixed(RECUSALS, money, CriterionKind.RECUSALS),
                        fixed(ASSETS, money, CriterionKind.ASSETS_DECLARATION),
                        fixed(SPOUSE_ACTIVITY, money, CriterionKind.SPOUSE_ACTIVITY),
                        fixed(GIFTS, money, CriterionKind.GIFTS),
                        fixed(DECLARED_MEETINGS, money, CriterionKind.DECLARED_MEETINGS),
                        fixed(HATVP_OPINIONS, money, CriterionKind.HATVP_OPINIONS),
                        fixed(CAMPAIGN_ACCOUNTS, money, CriterionKind.CAMPAIGN_ACCOUNTS),
                        fixed(PARTY_LOANS, money, CriterionKind.PARTY_LOANS),
                        fixed(PARLIAMENTARY_RESERVE, money, CriterionKind.PARLIAMENTARY_RESERVE),
                        fixed(MANAGEMENT_MANDATE, money, CriterionKind.MANAGEMENT_MANDATE),
                        fixed(INTERESTS, money, CriterionKind.INTERESTS_DECLARATION),
                        fixed(LOBBYING, money, CriterionKind.LOBBYING),
                        fixed(PUBLIC_MONEY, money, CriterionKind.PUBLIC_MONEY),
                    ),
                ),
                FamilyNode(
                    party,
                    listOf(
                        fixed(PARTY_CURRENT, party, CriterionKind.PARTY_CURRENT),
                        fixed(PARTY_ROLE, party, CriterionKind.PARTY_ROLE),
                        fixed(PARTY_HISTORY, party, CriterionKind.PARTY_HISTORY),
                        fixed(PARTY_FINANCING, party, CriterionKind.PARTY_FINANCING),
                        fixed(PARTY_PUBLIC_AID, party, CriterionKind.PARTY_PUBLIC_AID),
                        fixed(PARTY_ACCOUNTS, party, CriterionKind.PARTY_ACCOUNTS),
                        fixed(PARTY_SEATS, party, CriterionKind.PARTY_SEATS),
                        fixed(PARTY_EUROPEAN, party, CriterionKind.PARTY_EUROPEAN),
                        fixed(PARTY_PROMISES, party, CriterionKind.PARTY_PROMISES),
                        fixed(PARTY_CASES, party, CriterionKind.PARTY_CASES),
                    ),
                ),
                FamilyNode(
                    career,
                    listOf(
                        fixed(CURRENT_FUNCTION, career, CriterionKind.CURRENT_FUNCTION),
                        fixed(CURRENT_MANDATES, career, CriterionKind.CURRENT_MANDATES),
                        fixed(PAST_MANDATES, career, CriterionKind.PAST_MANDATES),
                        fixed(EXTRA_PARLIAMENTARY, career, CriterionKind.EXTRA_PARLIAMENTARY_BODIES),
                        fixed(FRIENDSHIP_GROUPS, career, CriterionKind.FRIENDSHIP_GROUPS),
                    ),
                ),
                FamilyNode(CriterionFamily.PACTE, measures),
                FamilyNode(
                    candidacy,
                    listOf(
                        fixed(CANDIDACY_DECLARATION, candidacy, CriterionKind.CANDIDACY_DECLARATION),
                        fixed(OFFICIAL_LIST, candidacy, CriterionKind.OFFICIAL_LIST),
                        fixed(ENDORSEMENTS, candidacy, CriterionKind.ENDORSEMENTS),
                        fixed(SPONSORSHIPS, candidacy, CriterionKind.SPONSORSHIPS),
                        fixed(CAMPAIGN_TEAM, candidacy, CriterionKind.CAMPAIGN_TEAM),
                    ),
                ),
                FamilyNode(
                    CriterionFamily.POPULARITY,
                    listOf(
                        fixed(POLLS_FIRST_ROUND, CriterionFamily.POPULARITY, CriterionKind.POLLS_FIRST_ROUND),
                        fixed(POLLS_SECOND_ROUND, CriterionFamily.POPULARITY, CriterionKind.POLLS_SECOND_ROUND),
                        fixed(POLLS_OTHER, CriterionFamily.POPULARITY, CriterionKind.POLLS_OTHER_HYPOTHESES),
                        fixed(POLLS_POPULARITY, CriterionFamily.POPULARITY, CriterionKind.POLLS_POPULARITY),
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
