package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.CandidatePhoto
import org.politisationpopulairefrancaise.core.decider.CandidateRow
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.decider.Pacte
import org.politisationpopulairefrancaise.core.decider.PacteStatus
import org.politisationpopulairefrancaise.core.decider.Position
import org.politisationpopulairefrancaise.core.elections.argent.MoneyCatalog
import org.politisationpopulairefrancaise.core.elections.argent.ParliamentaryActivity
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusationCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.paroles.StatementCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.PoliticalParty
import org.politisationpopulairefrancaise.core.voir.PublicPerson
import org.politisationpopulairefrancaise.core.voir.PublicRole
import org.politisationpopulairefrancaise.core.voir.RightOfReply
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentLinks
import org.politisationpopulairefrancaise.core.elections.scrutins.Candidacy as PublishedCandidacy
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyStatus as PublishedCandidacyStatus

/*
 * The sheet of a candidate (rubric « Élections », contract `docs/integration/elections.md`, sections 5 and 10):
 * the sheet of the person in « Voir », read another way. Nothing is copied and nothing is computed in the person's
 * place: every part is either what « Voir » and « Décider » publish, or empty with its reason. The same parts, in
 * the same order, for every candidate (cahier des charges, 9.2; code électoral, article L. 52-8).
 */

/**
 * The tabs of the sheet, in the order the owner fixed on 12 November 2026 (contract, section 10.4): « il faut
 * ajouter les onglets "affaires judiciaires" et "discours" ». The row of tabs scrolls sideways on a phone.
 */
enum class CandidateTab(val id: String) {
    DASHBOARD("tableau-de-bord"),
    PROGRAMME("programme"),
    PUBLIC_VOTES("votes-publics"),
    SPEECH("discours"),
    JUSTICE("affaires-judiciaires"),
    MONEY("argent-interets"),
    PARTY("parti"),
    HISTORY("historique"),
}

/**
 * The page of detail opened from a widget of the dashboard without being a tab: the published polls. The words and
 * justice, first opened this way, became the tabs « Discours » and « Affaires judiciaires ».
 */
enum class CandidateDetail(val id: String) {
    POPULARITY("popularite"),
}

/**
 * The widgets of the dashboard: the same ones, in this order and at the same size for everyone, never reordered
 * by the reader or by the data. « Voir tout » of a widget opens its tab ([tab]) or its page of detail ([detail]).
 */
enum class CandidateWidget(val id: String, val tab: CandidateTab? = null, val detail: CandidateDetail? = null) {
    IDENTITY("identite"),
    RESULTS("resultats", tab = CandidateTab.HISTORY),
    POPULARITY("popularite", detail = CandidateDetail.POPULARITY),
    PARTY("parti", tab = CandidateTab.PARTY),
    POSITIONS("prises-de-position", tab = CandidateTab.SPEECH),
    HISTORY("historique", tab = CandidateTab.HISTORY),
    PROGRAMME("programme", tab = CandidateTab.PROGRAMME),
    JUSTICE("justice-et-probite", tab = CandidateTab.JUSTICE),
    MONEY("argent-et-interets", tab = CandidateTab.MONEY),
    TRANSPARENCY("transparence-et-engagements", tab = CandidateTab.PROGRAMME),
    ;

    companion object {
        /**
         * The dashboard never holds more cards than this: nine in the design of section 5, one more since the owner
         * asked for « Argent et intérêts » (section 10.7).
         */
        const val MAX: Int = 10

        val dashboard: List<CandidateWidget> = entries.toList()
    }
}

/** Why a part of the sheet is empty. It is always said in words, never filled in. */
enum class EmptyReason {
    /** Nothing was published about this, for this person, to this day. */
    NOTHING_PUBLISHED,

    /** The person holds no parliamentary mandate: no public ballot bears their name. */
    NO_PARLIAMENTARY_MANDATE,

    /** The sheet of the person names no party. */
    NO_PARTY,

    /** The person is in no comparator: no programme was gathered theme by theme. */
    NOT_IN_A_COMPARATOR,

    /** The Constitution Citoyenne et Démocratique was not sent to this person (or not sent to anyone yet). */
    CONSTITUTION_NOT_SENT,
}

/** A part of the sheet: filled with what is published, or empty with its reason. */
sealed interface Slot<out T> {
    data class Filled<T>(val value: T) : Slot<T>
    data class Empty(val reason: EmptyReason) : Slot<Nothing>

    val valueOrNull: T?
        get() = when (this) {
            is Filled -> value
            is Empty -> null
        }

    val reasonOrNull: EmptyReason?
        get() = when (this) {
            is Filled -> null
            is Empty -> reason
        }
}

/** Where a candidacy stands: declared in public, named by the official list, or withdrawn. */
enum class CandidacyStatus { DECLARED, OFFICIAL, WITHDRAWN }

/**
 * The candidacy the sheet shows: its status with the date of the step that gives it and, when the candidacy comes
 * from the candidacies of the ballots lot, who reported that step ([source]) and the page ([url]). Without them the
 * candidacy comes from the sheet of a comparator, which gives no day for a declaration (D-251: no request any more).
 */
data class Candidacy(
    val election: Election,
    val status: CandidacyStatus,
    val date: CivilDate?,
    val source: String? = null,
    val url: String? = null,
)

/** One theme of the programme: the published position of the candidate, or none (said so). */
data class ProgrammeTheme(val theme: String, val position: Position?)

/** The themes of the comparator the candidate is in, in the order of its sheet: the same for every candidate. */
data class CandidateProgramme(val sheet: ComparatorSheet, val themes: List<ProgrammeTheme>)

/** Words of the person, quoted with their date: from a sourced fact of « Voir » or from a position of the comparator. */
data class CitedWords(val text: String, val date: CivilDate, val fact: Fact?, val position: Position?)

/** The line of the candidate in the public table of the Constitution Citoyenne et Démocratique. */
data class ConstitutionAnswer(val pacte: Pacte, val row: CandidateRow, val deadlinePassed: Boolean)

class CandidateProfile(
    val person: PublicPerson,
    /** The sheet of the current party in « Voir », when the person's sheet names one. */
    val party: Slot<PoliticalParty>,
    /** Every party the person belonged to, the current one first. */
    val parties: PartyHistory,
    val candidacy: Candidacy?,
    /** The comparator the person is in, when there is one: its themes, its words, its photos, its parties by period. */
    val sheet: ComparatorSheet?,
    /** The mandate held today, the first of the sheet (the sheet lists the current ones first). */
    val currentMandate: Mandate?,
    /** Every mandate, with its dates as the source gives them, the current ones first. */
    val mandates: List<CandidateMandate>,
    /** The functions that are not elective mandates, on their own lines, the current ones first. */
    val functions: List<PublicFunction>,
    /** Every sourced fact of « Voir » that names the person, the latest first. */
    val facts: List<Fact>,
    val timeline: CandidateTimeline,
    val results: ResultsSummary,
    /** Every election the person stood in whose official results are held, the latest first. */
    val elections: List<ElectionRounds>,
    val popularity: PopularitySummary,
    /** The tab « Discours »: the contradictions first, then the commitments and promises, then the positions by theme. */
    val speech: CandidateSpeech,
    /** The tab « Affaires judiciaires »: the four sections, the violences first, each with its numbers. */
    val justice: JusticeBoard,
    /** The tab « Argent et intérêts ». */
    val money: CandidateMoney,
    /** « Activité au Parlement »: raw numbers by assembly and mandate, the latest mandate first. */
    val activity: List<ParliamentaryActivity>,
    /** The bodies besides the assembly and the groups joined, the current ones first. */
    val bodies: List<ParliamentaryBody>,
    /** The disciplinary sanctions pronounced by an assembly, the latest first. */
    val sanctions: List<DisciplinarySanction>,
    val lastWords: Slot<CitedWords>,
    val lastVote: Slot<Fact>,
    val programme: Slot<CandidateProgramme>,
    val constitution: Slot<ConstitutionAnswer>,
    /** The link to the declaration of interests held by the HATVP, when a source of the sheet gives it. */
    val interestsDeclaration: Source?,
    /** « Dans la presse »: the mentions of the press about the participation of the person, the latest first. */
    val press: List<PressMention>,
    /** The rights of reply published under the sheet of the person, oldest first. */
    val replies: List<RightOfReply>,
    /** The day the sheet was assembled: « rien de publié au … ». */
    val today: CivilDate,
) {
    val address: ContentAddress get() = person.address
    val name: String get() = person.name

    /** When the person joined the current party, as precisely as the source says; null is said « non renseignée ». */
    val partySince: PartialDate? get() = parties.current?.from

    val holdsParliamentaryMandate: Boolean get() = person.roles.any { it in PARLIAMENTARY }

    /** The official identifier of the person as a member of an assembly, when the sheet carries one: the key to their nominal votes. */
    val memberId: String? get() = ParliamentLinks.memberId(person.article.event)

    /** The official photo of the person, with its author, its licence and its source, when the comparator holds one. */
    val photo: CandidatePhoto? get() = sheet?.photoOf(address)

    /** The judicial cases, the latest first: each with the stage of its procedure. */
    val cases: List<Fact> get() = facts.filter { it.kind == FactKind.CASE }

    companion object {
        private val PARLIAMENTARY = setOf(PublicRole.DEPUTY, PublicRole.SENATOR, PublicRole.MEP)

        /** The themes of the programme shown on the dashboard: the first ones of the sheet, the same for everyone. */
        const val DASHBOARD_THEMES: Int = 3

        /** The points of the small timeline of the dashboard. */
        const val DASHBOARD_TIMELINE: Int = 3

        /**
         * Assembles the sheet of [candidate] from the catalogs of the device; null when « Voir » has no sheet of
         * this person (the page then says so). Nothing is invented: an absent piece of data gives an empty part.
         * [epochSeconds] is the moment of the reading: it tells whether a ballot is being held (the polls and their
         * average are then hidden). By default, noon of [today].
         */
        fun build(
            candidate: ContentAddress,
            voir: VoirCatalog,
            decider: DeciderCatalog,
            results: CandidateResultsSource,
            today: CivilDate,
            polls: PollCatalog = PollCatalog.EMPTY,
            epochSeconds: Long = ParisTime.toEpochSeconds(today, 12, 0),
            statements: StatementCatalog = StatementCatalog.EMPTY,
            candidacies: CandidacyCatalog = CandidacyCatalog.EMPTY,
            press: CandidatePressSource = CandidatePressSource.None,
            accusations: PublicAccusationCatalog = PublicAccusationCatalog.EMPTY,
            money: MoneyCatalog = MoneyCatalog.EMPTY,
            parliament: CandidateParliamentSource = CandidateParliamentSource.None,
        ): CandidateProfile? {
            val person = voir.person(candidate) ?: return null
            val facts = voir.factsAbout(candidate)
            val own = results.resultsOf(candidate)
            val sheet = decider.comparators.firstOrNull { candidate in it.candidates }
            val programme = sheet?.let { s ->
                decider.grid(s, voir).rows.firstOrNull { it.candidate == candidate }
                    ?.let { row -> CandidateProgramme(s, row.cells.map { ProgrammeTheme(it.theme, it.position) }) }
            }
            // The candidacies declared in public (ballots lot) come first; without one, the sheet of the comparator.
            val candidacy = candidacies.of(candidate).firstOrNull()?.let { candidacyOf(it) } ?: sheet?.let { candidacyOf(candidate, it) }
            val parties = PartyHistory.of(person, voir)
            val constitution = constitutionOf(candidate, voir, decider, today)
            val speech = CandidateSpeech.build(facts, statements.statementsOf(candidate), statements.changesOf(candidate))
            val bodies = parliament.bodiesOf(candidate).sortedWith(compareBy<ParliamentaryBody> { it.to != null }.thenByDescending { it.from?.earliest })
            val sanctions = parliament.sanctionsOf(candidate).sortedByDescending { it.date }
            val mandates = CandidateCareer.mandatesOf(person)
            val functions = CandidateCareer.functionsOf(person)
            val mentions = press.mentionsOf(candidate, CandidatePressSource.PARTICIPATION)
                .sortedWith(compareByDescending<PressMention> { it.date }.thenBy { it.media })
            return CandidateProfile(
                person = person,
                party = voir.partyOf(person)?.let { Slot.Filled(it) } ?: Slot.Empty(EmptyReason.NO_PARTY),
                parties = parties,
                candidacy = candidacy,
                sheet = sheet,
                currentMandate = mandates.firstOrNull { it.current }?.mandate,
                mandates = mandates,
                functions = functions,
                facts = facts,
                timeline = CandidateTimeline.build(mandates, facts, own, parties.memberships, candidacy, constitution, speech.changes, functions, bodies, sanctions),
                results = ResultsSummary.of(candidate, results),
                elections = ResultsSummary.elections(own),
                // The polls leave their catalog only through its own gate, which hides them on the two silent days of every round known on the device.
                popularity = PopularitySummary.of(candidate, polls, epochSeconds, PollFreeze.roundsOf(decider)),
                speech = speech,
                justice = JusticeBoard.build(facts.filter { it.kind == FactKind.CASE }, accusations.of(candidate)),
                money = CandidateMoney.of(
                    person, money,
                    candidateForPresidency = candidacies.of(candidate).any { it.kind == ElectionKind.PRESIDENTIELLE && !it.isWithdrawn },
                    today = today,
                ),
                activity = money.activitiesOf(candidate),
                bodies = bodies,
                sanctions = sanctions,
                lastWords = lastWords(facts, programme)?.let { Slot.Filled(it) } ?: Slot.Empty(EmptyReason.NOTHING_PUBLISHED),
                lastVote = facts.firstOrNull { it.kind == FactKind.VOTE }?.let { Slot.Filled(it) }
                    ?: Slot.Empty(if (person.roles.any { it in PARLIAMENTARY }) EmptyReason.NOTHING_PUBLISHED else EmptyReason.NO_PARLIAMENTARY_MANDATE),
                programme = programme?.let { Slot.Filled(it) } ?: Slot.Empty(EmptyReason.NOT_IN_A_COMPARATOR),
                constitution = constitution?.let { Slot.Filled(it) } ?: Slot.Empty(EmptyReason.CONSTITUTION_NOT_SENT),
                interestsDeclaration = (person.sources + facts.filter { it.kind == FactKind.INTERESTS }.flatMap { it.sources }).firstOrNull(::isHatvp),
                press = mentions,
                replies = voir.repliesTo(candidate),
                today = today,
            )
        }

        /** The candidacy as the ballots lot publishes it: its current step, with who reported it and the page. */
        private fun candidacyOf(published: PublishedCandidacy): Candidacy {
            val status = when (published.status) {
                PublishedCandidacyStatus.DECLARED -> CandidacyStatus.DECLARED
                PublishedCandidacyStatus.OFFICIAL -> CandidacyStatus.OFFICIAL
                PublishedCandidacyStatus.WITHDRAWN -> CandidacyStatus.WITHDRAWN
            }
            // The step that gives the current status; a declaration without its day is dated by the day it is known since.
            val step = when (published.status) {
                PublishedCandidacyStatus.WITHDRAWN -> published.withdrawn
                PublishedCandidacyStatus.OFFICIAL -> published.official
                PublishedCandidacyStatus.DECLARED -> null
            }
            val source = step?.source ?: published.declared.source
            val url = step?.url ?: published.declared.url
            return Candidacy(published.election, status, published.currentDay, source, url)
        }

        private fun candidacyOf(candidate: ContentAddress, sheet: ComparatorSheet): Candidacy {
            val official = sheet.officialList
            return if (official != null) {
                Candidacy(sheet.election, CandidacyStatus.OFFICIAL, official.date)
            } else {
                // Since D-251 a candidate is listed for a public declaration, never for a request: without a published
                // candidacy (the ballots lot), the sheet does not know the day of the declaration and says so.
                Candidacy(sheet.election, CandidacyStatus.DECLARED, null)
            }
        }

        /** The latest words quoted, from the facts and from the positions; the same day, the sourced fact first. */
        private fun lastWords(facts: List<Fact>, programme: CandidateProgramme?): CitedWords? {
            val fromFacts = facts.mapNotNull { fact -> fact.quote?.takeIf { it.isNotBlank() }?.let { CitedWords(it, fact.date, fact, null) } }
            // Only words with their exact day: a document dated by its year alone, or not at all, cannot be the latest.
            val fromPositions = programme?.themes.orEmpty().mapNotNull { it.position }.mapNotNull { p -> p.quote.date?.let { CitedWords(p.quote.text, it, null, p) } }
            return (fromFacts + fromPositions).maxWithOrNull(
                compareBy<CitedWords> { it.date }.thenBy { if (it.fact != null) 1 else 0 }.thenByDescending { it.text },
            )
        }

        /** The pact sent to the candidate whose table is open: the one being answered first (order of the catalog). */
        private fun constitutionOf(candidate: ContentAddress, voir: VoirCatalog, decider: DeciderCatalog, today: CivilDate): ConstitutionAnswer? {
            val pacte = decider.pactesOf(candidate).firstOrNull { it.status != PacteStatus.PROPOSED } ?: return null
            val board = decider.board(pacte, voir, today)
            val row = board.row(candidate) ?: return null
            return ConstitutionAnswer(pacte, row, board.deadlinePassed)
        }

        /** A source held by the Haute Autorité pour la transparence de la vie publique, by the host of its address. */
        private fun isHatvp(source: Source): Boolean {
            val host = source.url?.substringAfter("://")?.substringBefore('/')?.substringBefore(':')?.lowercase() ?: return false
            return host == "hatvp.fr" || host.endsWith(".hatvp.fr")
        }
    }
}
