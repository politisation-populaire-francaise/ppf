package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.elections.paroles.PositionChangePair
import org.politisationpopulairefrancaise.core.revendications.RevendicationThemes
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.PromiseStatus
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VotePosition

/*
 * The vertical timeline of a candidate and its filters. The complete list of the filters (families, kinds of
 * facts, periods, assemblies, themes), with where each piece of data comes from, is written for the owner in
 * `docs/integration/elections-frise-filtres.md`: this file and that document go together.
 */

/**
 * The families of the timeline, in the order of their filter chips: the same chips for every candidate, whatever
 * their sheet holds (an empty family says so in words).
 */
enum class TimelineCategory(val id: String) {
    MANDATE("mandats"),
    ELECTION("elections"),
    VOTE("votes"),
    STATEMENT("declarations"),
    JUSTICE("justice"),
    PARTY("parti"),
    INTERESTS("interets-et-argent-public"),
    COMMITMENT("engagements"),
    OTHER("autres-faits"),
    ;

    /** The kinds of facts of this family, in their order. */
    val subtypes: List<TimelineSubtype> get() = TimelineSubtype.entries.filter { it.category == this }

    companion object {
        val filters: List<TimelineCategory> = entries.toList()

        /** The family of a sourced fact of « Voir ». */
        fun of(kind: FactKind): TimelineCategory = when (kind) {
            FactKind.VOTE -> VOTE
            FactKind.PROMISE, FactKind.STATEMENT_VS_VOTE, FactKind.CONTRADICTED_STATEMENT, FactKind.OFFICIAL_STATEMENT -> STATEMENT
            FactKind.CASE -> JUSTICE
            FactKind.INTERESTS, FactKind.LOBBYING, FactKind.PUBLIC_MONEY -> INTERESTS
            FactKind.OFFICIAL_DECISION, FactKind.GOVERNMENT_RESPONSE, FactKind.MOBILISATION, FactKind.LIBERTY -> OTHER
        }
    }
}

/**
 * Every kind of point the timeline can hold, each in its family: the second level of the filters. A kind is
 * always a fact of the data (the position of a vote, the stage of a procedure, what became of a promise), never a
 * judgement of the application.
 */
enum class TimelineSubtype(val id: String, val category: TimelineCategory) {
    MANDATE_BEGAN("debut-de-mandat", TimelineCategory.MANDATE),
    MANDATE_ENDED("fin-de-mandat", TimelineCategory.MANDATE),
    FUNCTION_BEGAN("debut-de-fonction", TimelineCategory.MANDATE),
    FUNCTION_ENDED("fin-de-fonction", TimelineCategory.MANDATE),
    EXTRA_PARLIAMENTARY("organismes-extra-parlementaires", TimelineCategory.MANDATE),
    FRIENDSHIP_GROUP("groupes-d-amitie-et-d-etudes", TimelineCategory.MANDATE),

    CANDIDACY("candidature", TimelineCategory.ELECTION),
    FIRST_ROUND("resultat-premier-tour", TimelineCategory.ELECTION),
    SECOND_ROUND("resultat-second-tour", TimelineCategory.ELECTION),

    VOTE_FOR("vote-pour", TimelineCategory.VOTE),
    VOTE_AGAINST("vote-contre", TimelineCategory.VOTE),
    VOTE_ABSTENTION("vote-abstention", TimelineCategory.VOTE),
    VOTE_NOT_VOTING("vote-non-votant", TimelineCategory.VOTE),
    VOTE_ABSENT("vote-absent", TimelineCategory.VOTE),

    PROMISE_KEPT("promesse-tenue", TimelineCategory.STATEMENT),
    PROMISE_IN_PROGRESS("promesse-en-cours", TimelineCategory.STATEMENT),
    PROMISE_ABANDONED("promesse-abandonnee", TimelineCategory.STATEMENT),
    PROMISE_CONTRARY("promesse-contraire", TimelineCategory.STATEMENT),
    WORDS_AND_VOTE("parole-et-vote", TimelineCategory.STATEMENT),
    CONTRADICTED_STATEMENT("declaration-contredite", TimelineCategory.STATEMENT),
    OFFICIAL_STATEMENT("declaration-officielle", TimelineCategory.STATEMENT),

    /** A change of position: two statements of the catalog of the ballots lot, on the same subject. */
    POSITION_CHANGE("changement-de-position", TimelineCategory.STATEMENT),

    INVESTIGATION("enquete", TimelineCategory.JUSTICE),
    INDICTMENT("mise-en-examen", TimelineCategory.JUSTICE),
    TRIAL("proces", TimelineCategory.JUSTICE),
    FIRST_INSTANCE_CONVICTION("condamnation-premiere-instance", TimelineCategory.JUSTICE),
    APPEAL("appel", TimelineCategory.JUSTICE),
    FINAL_CONVICTION("condamnation-definitive", TimelineCategory.JUSTICE),
    ACQUITTAL("relaxe", TimelineCategory.JUSTICE),
    DISMISSAL("non-lieu", TimelineCategory.JUSTICE),
    NO_FURTHER_ACTION("classement-sans-suite", TimelineCategory.JUSTICE),
    DISCIPLINARY_SANCTION("sanctions-disciplinaires-au-parlement", TimelineCategory.JUSTICE),
    ELECTION_JUDGE_DECISION("decision-du-juge-de-l-election", TimelineCategory.JUSTICE),

    PARTY_JOINED("adhesion", TimelineCategory.PARTY),
    PARTY_LEFT("depart", TimelineCategory.PARTY),

    INTERESTS_DECLARED("interets", TimelineCategory.INTERESTS),
    LOBBYING("influence", TimelineCategory.INTERESTS),
    PUBLIC_MONEY("argent-public", TimelineCategory.INTERESTS),

    CONSTITUTION_ANSWER("reponse-a-la-constitution", TimelineCategory.COMMITMENT),

    OFFICIAL_DECISION("decision-officielle", TimelineCategory.OTHER),
    GOVERNMENT_RESPONSE("reponse-du-gouvernement", TimelineCategory.OTHER),
    MOBILISATION("mobilisation", TimelineCategory.OTHER),
    LIBERTY("libertes-publiques", TimelineCategory.OTHER),
    ;

    companion object {
        /** The kind of a sourced fact of « Voir »; null when the fact does not say (a vote without its position). */
        fun of(fact: Fact): TimelineSubtype? = when (fact.kind) {
            FactKind.VOTE -> when (fact.vote) {
                VotePosition.FOR -> VOTE_FOR
                VotePosition.AGAINST -> VOTE_AGAINST
                VotePosition.ABSTENTION -> VOTE_ABSTENTION
                VotePosition.NOT_VOTING -> VOTE_NOT_VOTING
                VotePosition.ABSENT -> VOTE_ABSENT
                null -> null
            }
            FactKind.PROMISE -> when (fact.promise) {
                PromiseStatus.KEPT -> PROMISE_KEPT
                PromiseStatus.IN_PROGRESS -> PROMISE_IN_PROGRESS
                PromiseStatus.ABANDONED -> PROMISE_ABANDONED
                PromiseStatus.CONTRARY -> PROMISE_CONTRARY
                null -> null
            }
            FactKind.STATEMENT_VS_VOTE -> WORDS_AND_VOTE
            FactKind.CONTRADICTED_STATEMENT -> CONTRADICTED_STATEMENT
            FactKind.OFFICIAL_STATEMENT -> OFFICIAL_STATEMENT
            FactKind.CASE -> when (fact.procedure) {
                ProcedureStage.INVESTIGATION -> INVESTIGATION
                ProcedureStage.INDICTMENT -> INDICTMENT
                ProcedureStage.TRIAL -> TRIAL
                ProcedureStage.FIRST_INSTANCE_CONVICTION -> FIRST_INSTANCE_CONVICTION
                ProcedureStage.APPEAL -> APPEAL
                ProcedureStage.FINAL_CONVICTION -> FINAL_CONVICTION
                ProcedureStage.ACQUITTAL -> ACQUITTAL
                ProcedureStage.DISMISSAL -> DISMISSAL
                ProcedureStage.NO_FURTHER_ACTION -> NO_FURTHER_ACTION
                ProcedureStage.DISCIPLINARY_SANCTION -> DISCIPLINARY_SANCTION
                ProcedureStage.ELECTION_JUDGE_DECISION -> ELECTION_JUDGE_DECISION
                null -> null
            }
            FactKind.INTERESTS -> INTERESTS_DECLARED
            FactKind.LOBBYING -> LOBBYING
            FactKind.PUBLIC_MONEY -> PUBLIC_MONEY
            FactKind.OFFICIAL_DECISION -> OFFICIAL_DECISION
            FactKind.GOVERNMENT_RESPONSE -> GOVERNMENT_RESPONSE
            FactKind.MOBILISATION -> MOBILISATION
            FactKind.LIBERTY -> LIBERTY
        }
    }
}

/**
 * Where a mandate is held or a vote is cast: the « assemblées » of the filters, institutions and local councils
 * included. Read from the title of the mandate by a published rule of words ([of]), the same for everyone.
 */
enum class TimelineAssembly(val id: String, val parliamentary: Boolean = false) {
    NATIONAL_ASSEMBLY("assemblee-nationale", parliamentary = true),
    SENATE("senat", parliamentary = true),
    EUROPEAN_PARLIAMENT("parlement-europeen", parliamentary = true),
    GOVERNMENT("gouvernement"),
    PRESIDENCY("presidence-de-la-republique"),
    REGION("conseil-regional"),
    DEPARTMENT("conseil-departemental"),
    INTERCOMMUNALITY("intercommunalite"),
    COMMUNE("commune"),
    ;

    companion object {
        /**
         * The assembly of a mandate, from the words of its title (accents and capitals aside), in this order:
         * « président(e) de la République » ; « ministre » or « secrétaire d'État » ; « europe » ; « député » or
         * « assemblée nationale » ; « sénat » ; « régional » ; « départemental » or « général » ; « métropol »,
         * « communaut » or « intercommunal » ; « maire », « municipal » or « adjoint ». Null when no word matches:
         * the mandate then shows only without the filter of the assemblies.
         */
        fun of(mandate: Mandate): TimelineAssembly? {
            val title = " " + FrenchText.fold(mandate.title) + " "
            fun has(word: String) = title.contains(word)
            return when {
                has("president de la republique") || has("presidente de la republique") -> PRESIDENCY
                has("ministre") || has("secretaire d etat") -> GOVERNMENT
                has("europe") -> EUROPEAN_PARLIAMENT
                has(" depute") || has("assemblee nationale") -> NATIONAL_ASSEMBLY
                has(" senat") -> SENATE
                has("regional") -> REGION
                has("departemental") || has("conseiller general") || has("conseillere generale") || has("conseil general") -> DEPARTMENT
                has("metropol") || has("communaut") || has("intercommunal") -> INTERCOMMUNALITY
                has(" maire") || has("municipal") || has(" adjoint") -> COMMUNE
                else -> null
            }
        }
    }
}

/** What happened at one point of the timeline. */
sealed interface TimelineEvent {
    /** The person took up a mandate or a function. */
    data class MandateBegan(val mandate: Mandate) : TimelineEvent

    /** A mandate or a function ended. */
    data class MandateEnded(val mandate: Mandate) : TimelineEvent

    /** A sourced fact of « Voir » about the person. */
    data class AboutFact(val fact: Fact) : TimelineEvent

    /** The official result of one round of an election. */
    data class RoundResult(val result: CandidateRoundResult) : TimelineEvent

    /** The person declared their candidacy, or the official list was published. */
    data class CandidacyDeclared(val candidacy: Candidacy) : TimelineEvent

    /** The person joined a party. */
    data class PartyJoined(val membership: PartyMembership) : TimelineEvent

    /** The person left a party. */
    data class PartyLeft(val membership: PartyMembership) : TimelineEvent

    /** The answer of the person to the Constitution Citoyenne et Démocratique was received. */
    data class ConstitutionAnswered(val answer: ConstitutionAnswer) : TimelineEvent

    /** The person took up a function that is not an elective mandate (presidency of a group…). */
    data class FunctionBegan(val function: PublicFunction) : TimelineEvent

    /** Such a function ended. */
    data class FunctionEnded(val function: PublicFunction) : TimelineEvent

    /** The person joined a body besides the assembly, or a group of friendship or of study. */
    data class BodyJoined(val body: ParliamentaryBody) : TimelineEvent

    /** The person left it. */
    data class BodyLeft(val body: ParliamentaryBody) : TimelineEvent

    /** An assembly pronounced a disciplinary sanction against the person. */
    data class SanctionPronounced(val sanction: DisciplinarySanction) : TimelineEvent

    /** The person took another position on a subject: placed at the day of the later statement. */
    data class PositionChanged(val change: PositionChangePair) : TimelineEvent
}

/** One dated point of the timeline. [key] is stable, to remember what is unfolded. */
data class TimelineEntry(
    val key: String,
    val date: CivilDate,
    val category: TimelineCategory,
    val event: TimelineEvent,
    /** The kind of the point inside its family, when the data says it. */
    val subtype: TimelineSubtype? = null,
    /** The assembly the point belongs to, when it can be told. */
    val assembly: TimelineAssembly? = null,
    /** The themes of the point (identifiers of the themes of the demands), from the topics of the fact. */
    val themes: List<String> = emptyList(),
    /** How precisely the source dates the point: a year alone is shown as a year, [date] then only orders. */
    val precision: DatePrecision = DatePrecision.DAY,
) {
    val year: Int get() = date.year
}

/** What the reader chose to see of the timeline. Kept on the device, like every choice of the sheet. */
data class TimelineSelection(
    val category: TimelineCategory? = null,
    val subtype: TimelineSubtype? = null,
    val period: Lookback = Lookback.ALL,
    val assembly: TimelineAssembly? = null,
    val theme: String? = null,
) {
    /** How many refinements are set beside the family: shown on the « Filtres » button. */
    val refinements: Int get() = listOf(subtype != null, period != Lookback.ALL, assembly != null, theme != null).count { it }

    val isEmpty: Boolean get() = category == null && refinements == 0

    /** Another family: the kind chosen in the previous one no longer applies. */
    fun with(category: TimelineCategory?): TimelineSelection = copy(category = category, subtype = subtype?.takeIf { it.category == category })

    fun matches(entry: TimelineEntry, today: CivilDate): Boolean =
        (category == null || entry.category == category) &&
            (subtype == null || entry.subtype == subtype) &&
            period.covers(entry.date, today) &&
            (assembly == null || entry.assembly == assembly) &&
            (theme == null || theme in entry.themes)
}

/**
 * The timeline of a candidate: mandates, sourced facts, electoral results, parties and commitments merged, the
 * latest first.
 *
 * The published rule of entry, the same for everyone (contract, section 5: « ce qui entre dans les faits marquants
 * suit une règle publiée ») : every mandate and every function of the sheet enters at its start and, when it ended, at its end; every
 * sourced fact of « Voir » that names the person enters at its date, whatever its kind and whatever it says; every
 * official result enters at the date of its round; a dated candidacy, every dated entry into or departure from a
 * party, every change of position and the answer to the Constitution Citoyenne et Démocratique enter at their date. Nothing is selected,
 * weighted or left out by hand. A mandate without any date cannot be placed: it is listed in [undated], never given
 * a guessed date.
 */
class CandidateTimeline(val entries: List<TimelineEntry>, val undated: List<Mandate>) {

    /** The entries of one family; all of them without a filter. */
    fun filtered(category: TimelineCategory?): List<TimelineEntry> = if (category == null) entries else entries.filter { it.category == category }

    /** The entries the reader chose to see. */
    fun filtered(selection: TimelineSelection, today: CivilDate): List<TimelineEntry> =
        if (selection.isEmpty) entries else entries.filter { selection.matches(it, today) }

    /** The latest entries, for the small timeline of the dashboard. */
    fun latest(count: Int): List<TimelineEntry> = entries.take(count)

    companion object {
        val EMPTY = CandidateTimeline(emptyList(), emptyList())

        fun build(
            mandates: List<CandidateMandate>,
            facts: List<Fact>,
            results: List<CandidateRoundResult>,
            memberships: List<PartyMembership> = emptyList(),
            candidacy: Candidacy? = null,
            constitution: ConstitutionAnswer? = null,
            changes: List<PositionChangePair> = emptyList(),
            functions: List<PublicFunction> = emptyList(),
            bodies: List<ParliamentaryBody> = emptyList(),
            sanctions: List<DisciplinarySanction> = emptyList(),
        ): CandidateTimeline {
            val plain = mandates.map { it.mandate }
            val entries = buildList {
                mandates.forEachIndexed { index, held ->
                    val mandate = held.mandate
                    val assembly = TimelineAssembly.of(mandate)
                    // A year or a month alone is placed at its first day (the end at its last) and shown as the source gives it.
                    held.from?.let { add(TimelineEntry("mandat-$index-debut", it.earliest, TimelineCategory.MANDATE, TimelineEvent.MandateBegan(mandate), TimelineSubtype.MANDATE_BEGAN, assembly, precision = it.precision)) }
                    held.to?.let { add(TimelineEntry("mandat-$index-fin", it.latest, TimelineCategory.MANDATE, TimelineEvent.MandateEnded(mandate), TimelineSubtype.MANDATE_ENDED, assembly, precision = it.precision)) }
                }
                functions.forEachIndexed { index, function ->
                    function.from?.let { add(TimelineEntry("fonction-$index-debut", it.earliest, TimelineCategory.MANDATE, TimelineEvent.FunctionBegan(function), TimelineSubtype.FUNCTION_BEGAN, precision = it.precision)) }
                    function.to?.let { add(TimelineEntry("fonction-$index-fin", it.latest, TimelineCategory.MANDATE, TimelineEvent.FunctionEnded(function), TimelineSubtype.FUNCTION_ENDED, precision = it.precision)) }
                }
                bodies.forEachIndexed { index, body ->
                    val subtype = if (body.kind == BodyKind.EXTRA_PARLIAMENTARY) TimelineSubtype.EXTRA_PARLIAMENTARY else TimelineSubtype.FRIENDSHIP_GROUP
                    body.from?.let { add(TimelineEntry("organisme-$index-debut", it.earliest, TimelineCategory.MANDATE, TimelineEvent.BodyJoined(body), subtype, precision = it.precision)) }
                    body.to?.let { add(TimelineEntry("organisme-$index-fin", it.latest, TimelineCategory.MANDATE, TimelineEvent.BodyLeft(body), subtype, precision = it.precision)) }
                }
                sanctions.forEachIndexed { index, sanction ->
                    add(TimelineEntry("sanction-$index", sanction.date, TimelineCategory.JUSTICE, TimelineEvent.SanctionPronounced(sanction), TimelineSubtype.DISCIPLINARY_SANCTION))
                }
                facts.distinctBy { it.address }.forEach { fact ->
                    add(
                        TimelineEntry(
                            key = "fait-${fact.address.identifier}",
                            date = fact.date,
                            category = TimelineCategory.of(fact.kind),
                            event = TimelineEvent.AboutFact(fact),
                            subtype = TimelineSubtype.of(fact),
                            assembly = assemblyOf(fact, plain),
                            themes = RevendicationThemes.of(fact.article.topics).map { it.id },
                            precision = fact.partialDate?.precision ?: DatePrecision.DAY,
                        ),
                    )
                }
                results.forEach { result ->
                    val subtype = if (result.round == 2) TimelineSubtype.SECOND_ROUND else TimelineSubtype.FIRST_ROUND
                    add(TimelineEntry("resultat-${result.election.id}-${result.round}", result.date, TimelineCategory.ELECTION, TimelineEvent.RoundResult(result), subtype))
                }
                val declaredOn = candidacy?.date
                if (candidacy != null && declaredOn != null) {
                    add(TimelineEntry("candidature-${candidacy.election.id}", declaredOn, TimelineCategory.ELECTION, TimelineEvent.CandidacyDeclared(candidacy), TimelineSubtype.CANDIDACY))
                }
                memberships.forEachIndexed { index, membership ->
                    // A year or a month alone is placed at its first day (the departure at its last), and shown as the source gives it.
                    membership.from?.let { add(TimelineEntry("parti-$index-adhesion", it.earliest, TimelineCategory.PARTY, TimelineEvent.PartyJoined(membership), TimelineSubtype.PARTY_JOINED, precision = it.precision)) }
                    membership.to?.let { add(TimelineEntry("parti-$index-depart", it.latest, TimelineCategory.PARTY, TimelineEvent.PartyLeft(membership), TimelineSubtype.PARTY_LEFT, precision = it.precision)) }
                }
                val engagement = constitution?.row?.engagement
                if (constitution != null && engagement != null) {
                    add(TimelineEntry("constitution-${constitution.pacte.address.identifier}", engagement.receivedOn, TimelineCategory.COMMITMENT, TimelineEvent.ConstitutionAnswered(constitution), TimelineSubtype.CONSTITUTION_ANSWER))
                }
                changes.forEachIndexed { index, change ->
                    add(
                        TimelineEntry(
                            key = "changement-$index",
                            date = change.later.saidOn,
                            category = TimelineCategory.STATEMENT,
                            event = TimelineEvent.PositionChanged(change),
                            subtype = TimelineSubtype.POSITION_CHANGE,
                            themes = change.change.themes,
                        ),
                    )
                }
            }.sortedWith(ORDER)
            return CandidateTimeline(entries, mandates.filter { it.from == null && it.to == null }.map { it.mandate })
        }

        /**
         * The assembly of a vote: the one where the person sat at that date, when exactly one parliamentary mandate
         * of the sheet covers the date. Told for the votes only (a vote, words set against a vote); never guessed.
         */
        private fun assemblyOf(fact: Fact, mandates: List<Mandate>): TimelineAssembly? {
            if (fact.kind != FactKind.VOTE && fact.kind != FactKind.STATEMENT_VS_VOTE) return null
            val seats = mandates.filter { mandate ->
                val start = mandate.start ?: return@filter false
                val end = mandate.end
                fact.date >= start && (end == null || fact.date <= end)
            }.mapNotNull { TimelineAssembly.of(it) }.filter { it.parliamentary }.distinct()
            return seats.singleOrNull()
        }

        /** The latest first; the same day, in the order of the families, then by title: never an editorial order. */
        private val ORDER: Comparator<TimelineEntry> = compareByDescending<TimelineEntry> { it.date }
            .thenBy { it.category.ordinal }
            .thenBy { sortTitle(it.event) }
            .thenBy { it.key }

        private fun sortTitle(event: TimelineEvent): String = FrenchText.fold(
            when (event) {
                is TimelineEvent.MandateBegan -> event.mandate.title
                is TimelineEvent.MandateEnded -> event.mandate.title
                is TimelineEvent.FunctionBegan -> event.function.title
                is TimelineEvent.FunctionEnded -> event.function.title
                is TimelineEvent.BodyJoined -> event.body.name
                is TimelineEvent.BodyLeft -> event.body.name
                is TimelineEvent.SanctionPronounced -> event.sanction.sanction
                is TimelineEvent.AboutFact -> event.fact.title.removePrefix(VoirCatalog.EXAMPLE_MARKER).trim()
                is TimelineEvent.RoundResult -> event.result.election.label
                is TimelineEvent.CandidacyDeclared -> event.candidacy.election.label
                is TimelineEvent.PartyJoined -> event.membership.name
                is TimelineEvent.PartyLeft -> event.membership.name
                is TimelineEvent.ConstitutionAnswered -> event.answer.pacte.title
                is TimelineEvent.PositionChanged -> event.change.subject
            },
        )
    }
}
