package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.CandidatePhoto
import org.politisationpopulairefrancaise.core.decider.CandidateRow
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.decider.Pacte
import org.politisationpopulairefrancaise.core.decider.PacteStatus
import org.politisationpopulairefrancaise.core.decider.Position
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.PoliticalParty
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.PublicPerson
import org.politisationpopulairefrancaise.core.voir.PublicRole
import org.politisationpopulairefrancaise.core.voir.RightOfReply
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentLinks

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
    TRANSPARENCY("transparence-et-engagements", tab = CandidateTab.PROGRAMME),
    ;

    companion object {
        /** The dashboard never holds more cards than this (contract, section 5). */
        const val MAX: Int = 9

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

/** Where a candidacy stands, with its date: declared (and added on request), or on the official list. */
enum class CandidacyStatus { DECLARED, OFFICIAL }

data class Candidacy(val election: Election, val status: CandidacyStatus, val date: CivilDate?)

/** One theme of the programme: the published position of the candidate, or none (said so). */
data class ProgrammeTheme(val theme: String, val position: Position?)

/** The themes of the comparator the candidate is in, in the order of its sheet: the same for every candidate. */
data class CandidateProgramme(val sheet: ComparatorSheet, val themes: List<ProgrammeTheme>)

/** Words of the person, quoted with their date: from a sourced fact of « Voir » or from a position of the comparator. */
data class CitedWords(val text: String, val date: CivilDate, val fact: Fact?, val position: Position?)

/** The line of the candidate in the public table of the Constitution Citoyenne et Démocratique. */
data class ConstitutionAnswer(val pacte: Pacte, val row: CandidateRow, val deadlinePassed: Boolean)

/**
 * The sections of the tab « Affaires judiciaires », the same three in the same order for everyone, each one said
 * empty when it is: the procedures in course with their exact stage, the final convictions, and the procedures
 * ended without a conviction (acquittals, dismissals, cases closed without further action). Never a total, never a
 * mark of alert; until a conviction is final the person is presumed innocent.
 */
enum class JusticeSection(val id: String) {
    ONGOING("procedures-en-cours"),
    FINAL_CONVICTIONS("condamnations-definitives"),
    ENDED_WITHOUT_CONVICTION("relaxes-non-lieux-classements"),
    ;

    companion object {
        fun of(stage: ProcedureStage): JusticeSection = when {
            stage == ProcedureStage.FINAL_CONVICTION -> FINAL_CONVICTIONS
            stage.endedWithoutConviction -> ENDED_WITHOUT_CONVICTION
            else -> ONGOING
        }
    }
}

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
    /** Every sourced fact of « Voir » that names the person, the latest first. */
    val facts: List<Fact>,
    val timeline: CandidateTimeline,
    val results: ResultsSummary,
    /** Every election the person stood in whose official results are held, the latest first. */
    val elections: List<ElectionRounds>,
    val popularity: PopularitySummary,
    /** The tab « Discours »: the contradictions first, then the commitments and promises, then the positions by theme. */
    val speech: CandidateSpeech,
    val lastWords: Slot<CitedWords>,
    val lastVote: Slot<Fact>,
    val programme: Slot<CandidateProgramme>,
    val constitution: Slot<ConstitutionAnswer>,
    /** The link to the declaration of interests held by the HATVP, when a source of the sheet gives it. */
    val interestsDeclaration: Source?,
    /** The rights of reply published under the sheet of the person, oldest first. */
    val replies: List<RightOfReply>,
    /** The day the sheet was assembled: « rien de publié au … ». */
    val today: CivilDate,
) {
    val address: ContentAddress get() = person.address
    val name: String get() = person.name

    /** The date the person joined the current party, when a membership gives it; null is said « non renseignée ». */
    val partySince: CivilDate? get() = parties.current?.from

    val holdsParliamentaryMandate: Boolean get() = person.roles.any { it in PARLIAMENTARY }

    /** The official identifier of the person as a member of an assembly, when the sheet carries one: the key to their nominal votes. */
    val memberId: String? get() = ParliamentLinks.memberId(person.article.event)

    /** The official photo of the person, with its author, its licence and its source, when the comparator holds one. */
    val photo: CandidatePhoto? get() = sheet?.photoOf(address)

    /** The judicial cases, the latest first: each with the stage of its procedure, never counted. */
    val cases: List<Fact> get() = facts.filter { it.kind == FactKind.CASE }

    /** The judicial cases of one section of « Affaires judiciaires », the latest first. */
    fun casesIn(section: JusticeSection): List<Fact> = cases.filter { case -> case.procedure?.let { JusticeSection.of(it) } == section }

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
            averages: CandidateAverageSource = CandidateAverageSource.None,
            statements: CandidateStatementsSource = CandidateStatementsSource.None,
        ): CandidateProfile? {
            val person = voir.person(candidate) ?: return null
            val facts = voir.factsAbout(candidate)
            val own = results.resultsOf(candidate)
            val sheet = decider.comparators.firstOrNull { candidate in it.candidates }
            val programme = sheet?.let { s ->
                decider.grid(s, voir).rows.firstOrNull { it.candidate == candidate }
                    ?.let { row -> CandidateProgramme(s, row.cells.map { ProgrammeTheme(it.theme, it.position) }) }
            }
            val candidacy = sheet?.let { candidacyOf(candidate, it) }
            val parties = PartyHistory.of(person, voir)
            val constitution = constitutionOf(candidate, voir, decider, today)
            val speech = CandidateSpeech.build(facts, statements.statementsOf(candidate), statements.changesOf(candidate))
            return CandidateProfile(
                person = person,
                party = voir.partyOf(person)?.let { Slot.Filled(it) } ?: Slot.Empty(EmptyReason.NO_PARTY),
                parties = parties,
                candidacy = candidacy,
                sheet = sheet,
                currentMandate = person.mandates.firstOrNull { it.current },
                facts = facts,
                timeline = CandidateTimeline.build(person.mandates, facts, own, parties.memberships, candidacy, constitution, speech.changes),
                results = ResultsSummary.of(candidate, results),
                elections = ResultsSummary.elections(own),
                // The polls leave their catalog only through its own gate, which hides them on the two silent days of every round known on the device.
                popularity = PopularitySummary.of(candidate, polls, epochSeconds, PollFreeze.roundsOf(decider), averages),
                speech = speech,
                lastWords = lastWords(facts, programme)?.let { Slot.Filled(it) } ?: Slot.Empty(EmptyReason.NOTHING_PUBLISHED),
                lastVote = facts.firstOrNull { it.kind == FactKind.VOTE }?.let { Slot.Filled(it) }
                    ?: Slot.Empty(if (person.roles.any { it in PARLIAMENTARY }) EmptyReason.NOTHING_PUBLISHED else EmptyReason.NO_PARLIAMENTARY_MANDATE),
                programme = programme?.let { Slot.Filled(it) } ?: Slot.Empty(EmptyReason.NOT_IN_A_COMPARATOR),
                constitution = constitution?.let { Slot.Filled(it) } ?: Slot.Empty(EmptyReason.CONSTITUTION_NOT_SENT),
                interestsDeclaration = (person.sources + facts.filter { it.kind == FactKind.INTERESTS }.flatMap { it.sources }).firstOrNull(::isHatvp),
                replies = voir.repliesTo(candidate),
                today = today,
            )
        }

        private fun candidacyOf(candidate: ContentAddress, sheet: ComparatorSheet): Candidacy {
            val official = sheet.officialList
            return if (official != null) {
                Candidacy(sheet.election, CandidacyStatus.OFFICIAL, official.date)
            } else {
                Candidacy(sheet.election, CandidacyStatus.DECLARED, sheet.requestOf(candidate)?.requestedOn)
            }
        }

        /** The latest words quoted, from the facts and from the positions; the same day, the sourced fact first. */
        private fun lastWords(facts: List<Fact>, programme: CandidateProgramme?): CitedWords? {
            val fromFacts = facts.mapNotNull { fact -> fact.quote?.takeIf { it.isNotBlank() }?.let { CitedWords(it, fact.date, fact, null) } }
            val fromPositions = programme?.themes.orEmpty().mapNotNull { it.position }.map { CitedWords(it.quote.text, it.quote.date, null, it) }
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
