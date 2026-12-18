package org.politisationpopulairefrancaise.core.decider.reel

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * The data of the candidates shown by the site: the acts measure by measure (format `ppf-actes/1`, D-246,
 * `docs/FORMATS.md`), and one sheet per person and per party (`ppf-decider-reel/1`). Rules of the method M17
 * held here and not in the pages: an act without a source that can be opened is not read at all; nothing is
 * scored nor ranked; the persons keep the order of the index (alphabetical); the only words derived are
 * « Pour », « Contre », « S'est contredit » and « Aucune position trouvée »; a contradiction is only what the
 * editorial team marked or acts for and against; the word « mensonge » is never produced.
 *
 * The data about real persons never enter the public repository: the server reads them from the directory named
 * by PPF_DECIDER_DATA_DIR; without it, the fictional set bundled with the site is served, marked [EXEMPLE].
 */

/** What kind of act it is; the identifiers are those of the files. */
enum class ActKind(val id: String, val label: String) {
    PROGRAMME("programme", "Programme"),
    VOTE("vote", "Vote"),
    SPEECH("discours", "Discours"),
    INTERVIEW("interview", "Interview"),
    OTHER("autre", "Autre acte");

    companion object {
        fun fromId(id: String?): ActKind? = entries.firstOrNull { it.id == id }
    }
}

/**
 * What an act says about the measure. The first three are those of `ppf-actes/1`; the last two only exist in the
 * sheet of a person: another proposal on the same subject, and a vote from which no position is deduced.
 */
enum class ActPosition(val id: String, val label: String) {
    FOR("pour", "Pour"),
    AGAINST("contre", "Contre"),
    ABSTENTION("abstention", "Abstention"),
    OTHER("autre", "Propose autre chose"),
    NOT_DEDUCED("non-deduite", "Aucune position déduite");

    /** True for the positions the comparator counts. */
    val takesSide: Boolean get() = this == FOR || this == AGAINST

    companion object {
        fun fromId(id: String?): ActPosition? = entries.firstOrNull { it.id == id }

        /** The positions a file `ppf-actes/1` may hold. */
        val COMPARABLE: Set<ActPosition> = setOf(FOR, AGAINST, ABSTENTION)
    }
}

/** The text tabs of the page « tous les actes ». */
enum class ActFilter(val id: String, val label: String) {
    ALL("tout", "Tout"),
    PROGRAMMES("programmes", "Programmes"),
    VOTES("votes", "Votes"),
    WORDS("paroles", "Paroles");

    fun accepts(kind: ActKind): Boolean = when (this) {
        ALL -> true
        PROGRAMMES -> kind == ActKind.PROGRAMME
        VOTES -> kind == ActKind.VOTE
        WORDS -> kind == ActKind.SPEECH || kind == ActKind.INTERVIEW || kind == ActKind.OTHER
    }

    companion object {
        fun fromId(id: String?): ActFilter = entries.firstOrNull { it.id == id } ?: ALL
    }
}

/** A date as precise as its source: a year, a month or a day, never completed. */
data class ActDate(val year: Int, val month: Int? = null, val day: Int? = null) : Comparable<ActDate> {
    override fun compareTo(other: ActDate): Int = compareValuesBy(this, other, { it.year }, { it.month ?: 0 }, { it.day ?: 0 })

    fun toFrench(): String = when {
        month != null && day != null -> CivilDate(year, month, day).toFrench()
        month != null -> CivilDate(year, month, 1).monthYearFrench()
        else -> year.toString()
    }

    fun toIso(): String = listOfNotNull(year.toString().padStart(4, '0'), month?.toString()?.padStart(2, '0'), day?.toString()?.padStart(2, '0')).joinToString("-")

    companion object {
        private val PATTERN = Regex("""(\d{4})(?:-(\d{2})(?:-(\d{2}))?)?""")

        fun parse(text: String?): ActDate? {
            val value = text?.trim() ?: return null
            val match = PATTERN.matchEntire(value) ?: return null
            val year = match.groupValues[1].toInt()
            val month = match.groupValues[2].toIntOrNull()
            val day = match.groupValues[3].toIntOrNull()
            if (month != null && month !in 1..12) return null
            if (day != null && CivilDate.parseIso(value) == null) return null
            return ActDate(year, month, day)
        }
    }
}

/** Where a fact can be checked: a web address, the name of the page, and the day it was read. */
data class SourceRef(val title: String, val url: String, val publisher: String? = null, val consultedOn: CivilDate? = null, val page: String? = null)

/** One act of one candidate on one measure, as the comparator reads it (`ppf-actes/1`). */
data class CandidateAct(
    val id: String,
    val candidate: String,
    val measure: String,
    val kind: ActKind,
    val label: String?,
    val date: ActDate,
    val quote: String?,
    val description: String?,
    val position: ActPosition,
    val source: SourceRef,
    val reference: String? = null,
    val contradicts: String? = null,
) {
    /** The short name of the act: its own when the file gives one, the name of its kind otherwise. */
    val name: String get() = label ?: kind.label
}

data class ActTheme(val id: String, val title: String)

data class ActMeasure(val id: String, val theme: String, val title: String)

/** What the acts of a candidate on a measure amount to, in words only. */
enum class MeasureVerdict(val label: String) {
    FOR("Pour"),
    AGAINST("Contre"),
    CONTRADICTED("S’est contredit"),
    NONE("Aucune position trouvée"),
}

/** The acts of one candidate on one measure, the most recent first, with what they amount to. */
data class MeasureRecord(val candidate: String, val measure: ActMeasure, val acts: List<CandidateAct>) {
    val forCount: Int get() = acts.count { it.position == ActPosition.FOR }
    val againstCount: Int get() = acts.count { it.position == ActPosition.AGAINST }

    val verdict: MeasureVerdict
        get() = when {
            forCount > 0 && againstCount > 0 -> MeasureVerdict.CONTRADICTED
            acts.any { contradicted(it) != null } -> MeasureVerdict.CONTRADICTED
            forCount > 0 -> MeasureVerdict.FOR
            againstCount > 0 -> MeasureVerdict.AGAINST
            else -> MeasureVerdict.NONE
        }

    /** The year of the oldest act, for « 4 actes depuis 2022 ». */
    val since: Int? get() = acts.minOfOrNull { it.date.year }

    /** The act that [act] contradicts, when it is among the acts of this candidate on this measure. */
    fun contradicted(act: CandidateAct): CandidateAct? = act.contradicts?.let { id -> acts.firstOrNull { it.id == id && it.id != act.id } }

    /** The line under the name of the candidate, in counts and words, never a score. */
    val summary: String
        get() = when (verdict) {
            MeasureVerdict.NONE -> if (acts.isEmpty()) "Rien trouvé à ce jour" else plural(acts.size, "acte", "actes") + ", aucun ne prend parti"
            MeasureVerdict.CONTRADICTED -> "${plural(forCount, "acte", "actes")} pour, $againstCount contre"
            else -> if (acts.size > 1) "Constant · ${acts.size} actes" + (since?.let { " depuis $it" } ?: "") else "1 acte relevé"
        }
}

fun plural(count: Int, one: String, many: String): String = "$count ${if (count > 1) many else one}"

/** What the team did to get the answer of one candidate to the Constitution Citoyenne et Démocratique. */
data class ConstitutionOutreach(
    val candidate: String,
    val contactedOn: CivilDate? = null,
    val remindedOn: List<CivilDate> = emptyList(),
    val signedOn: CivilDate? = null,
    val refusedOn: CivilDate? = null,
)

/** The four states of the block at the top of a sheet (D-246), with the same words for everyone. */
sealed interface ConstitutionStatus {
    val words: String
    val detail: String?

    data class Signed(val on: CivilDate?) : ConstitutionStatus {
        override val words: String get() = "A signé" + (on?.let { " le ${it.toFrench()}" } ?: "")
        override val detail: String? get() = null
    }

    data class Refused(val on: CivilDate?) : ConstitutionStatus {
        override val words: String get() = "A refusé de signer" + (on?.let { " le ${it.toFrench()}" } ?: "")
        override val detail: String? get() = null
    }

    data class NoAnswer(val contactedOn: CivilDate?, val remindedOn: List<CivilDate>) : ConstitutionStatus {
        override val words: String get() = "N’a pas signé"
        override val detail: String
            get() = listOfNotNull(
                contactedOn?.let { "Contacté le ${it.toFrench()}" },
                remindedOn.takeIf { it.isNotEmpty() }?.let { days -> (if (contactedOn == null) "Relancé le " else "relancé le ") + days.joinToString(", le ") { it.toFrench() } },
            ).joinToString(", ").let { if (it.isEmpty()) "Sans réponse à ce jour." else "$it. Sans réponse à ce jour." }
    }

    data object NotContacted : ConstitutionStatus {
        override val words: String get() = "Pas encore de contact"
        override val detail: String get() = "La Constitution Citoyenne et Démocratique ne lui a pas encore été envoyée."
    }

    companion object {
        /** No date is ever deduced: a signature or a refusal first, then a contact without answer, else nothing. */
        fun of(outreach: ConstitutionOutreach?): ConstitutionStatus = when {
            outreach?.signedOn != null -> Signed(outreach.signedOn)
            outreach?.refusedOn != null -> Refused(outreach.refusedOn)
            outreach != null && (outreach.contactedOn != null || outreach.remindedOn.isNotEmpty()) -> NoAnswer(outreach.contactedOn, outreach.remindedOn)
            else -> NotContacted
        }
    }
}

/** One point of « Son programme en dix points ». */
data class ProgrammePoint(val title: String, val detail: String?, val quote: String?, val theme: String?, val source: SourceRef)

/** Every measure and every act of an election, read from one file `ppf-actes/1`. */
class ActsCatalog(
    val election: String?,
    val themes: List<ActTheme>,
    val measures: List<ActMeasure>,
    val acts: List<CandidateAct>,
    val isExample: Boolean = false,
    val outreach: Map<String, ConstitutionOutreach> = emptyMap(),
    val programmes: Map<String, List<ProgrammePoint>> = emptyMap(),
    /** How many acts of the file were left out because they are not well formed. */
    val refusedActs: Int = 0,
) {
    private val byPair: Map<Pair<String, String>, List<CandidateAct>> = acts
        .groupBy { it.candidate to it.measure }
        .mapValues { (_, list) -> list.sortedWith(compareByDescending<CandidateAct> { it.date }.thenBy { it.id }) }

    fun measure(id: String?): ActMeasure? = measures.firstOrNull { it.id == id }

    fun theme(id: String?): ActTheme? = themes.firstOrNull { it.id == id }

    /** The themes that have a measure at least, in the order of the file. */
    val shownThemes: List<ActTheme> get() = themes.filter { theme -> measures.any { it.theme == theme.id } }

    fun record(candidate: String, measure: ActMeasure): MeasureRecord = MeasureRecord(candidate, measure, byPair[candidate to measure.id].orEmpty())

    companion object {
        val EMPTY = ActsCatalog(null, emptyList(), emptyList(), emptyList())

        const val FORMAT: String = "ppf-actes/1"

        /** A quotation stays short (right of quotation). */
        const val MAX_QUOTE: Int = 300

        /**
         * Reads a file `ppf-actes/1`; null when it is not one (not JSON, another format). Inside a file that is
         * one, what is not well formed is left out rather than shown half checked: a measure without its theme,
         * an act without its candidate, its measure, its kind, its date, a position of the format, a text
         * (quotation or description) or a source with a web address, a quotation longer than [MAX_QUOTE]. An act
         * that names an act to contradict that is not of the same candidate on the same measure keeps its text
         * and loses the mark.
         */
        fun parse(text: String): ActsCatalog? {
            val root = runCatching { JSON.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
            if (root.string("format") != FORMAT) return null
            val themes = root.objects("themes").mapNotNull { o ->
                ActTheme(o.string("id") ?: return@mapNotNull null, o.string("titre") ?: return@mapNotNull null)
            }.distinctBy { it.id }
            val themeIds = themes.map { it.id }.toSet()
            val measures = root.objects("mesures").mapNotNull { o ->
                val theme = o.string("theme")?.takeIf { it in themeIds } ?: return@mapNotNull null
                ActMeasure(o.string("id") ?: return@mapNotNull null, theme, o.string("titre") ?: return@mapNotNull null)
            }.distinctBy { it.id }
            val measureIds = measures.map { it.id }.toSet()
            val raw = root.objects("actes")
            val read = raw.mapNotNull { act(it, measureIds) }.distinctBy { it.id }
            val byId = read.associateBy { it.id }
            val acts = read.map { act ->
                val other = act.contradicts?.let(byId::get)
                if (act.contradicts != null && (other == null || other.id == act.id || other.candidate != act.candidate || other.measure != act.measure)) act.copy(contradicts = null) else act
            }
            val outreach = root.objects("constitution").mapNotNull { o ->
                ConstitutionOutreach(
                    candidate = o.string("candidat") ?: return@mapNotNull null,
                    contactedOn = CivilDate.parseIso(o.string("contacte")),
                    remindedOn = (o["relances"] as? JsonArray).orEmpty().mapNotNull { CivilDate.parseIso((it as? JsonPrimitive)?.content) }.sorted(),
                    signedOn = CivilDate.parseIso(o.string("signe")),
                    refusedOn = CivilDate.parseIso(o.string("refuse")),
                )
            }.associateBy { it.candidate }
            val programmes = root.objects("programmes").mapNotNull { o ->
                val candidate = o.string("candidat") ?: return@mapNotNull null
                val shared = (o["source"] as? JsonObject)?.let(::actSource)
                val points = o.objects("points").mapNotNull { p ->
                    val source = (p["source"] as? JsonObject)?.let(::actSource) ?: shared ?: return@mapNotNull null
                    ProgrammePoint(p.string("titre") ?: return@mapNotNull null, p.string("detail"), null, null, source)
                }
                if (points.isEmpty()) null else candidate to points
            }.toMap()
            return ActsCatalog(
                root.string("election"), themes, measures, acts,
                isExample = root.string("origine") == "exemple",
                outreach = outreach, programmes = programmes, refusedActs = raw.size - acts.size,
            )
        }

        /** The source of an act of `ppf-actes/1`: `titre`, `url`, `consulte`. */
        private fun actSource(s: JsonObject): SourceRef? {
            val url = s.string("url")?.takeIf(::isWebAddress) ?: return null
            return SourceRef(s.string("titre") ?: return null, url, consultedOn = CivilDate.parseIso(s.string("consulte")))
        }

        private fun act(o: JsonObject, measures: Set<String>): CandidateAct? {
            val source = (o["source"] as? JsonObject)?.let(::actSource) ?: return null
            val quote = o.string("citation")
            val description = o.string("description")
            if (quote == null && description == null) return null
            if (quote != null && quote.length > MAX_QUOTE) return null
            return CandidateAct(
                id = o.string("id") ?: return null,
                candidate = o.string("candidat") ?: return null,
                measure = o.string("mesure")?.takeIf { it in measures } ?: return null,
                kind = ActKind.fromId(o.string("type")) ?: return null,
                label = o.string("titre"),
                date = ActDate.parse(o.string("date")) ?: return null,
                quote = quote,
                description = description,
                position = ActPosition.fromId(o.string("position"))?.takeIf { it in ActPosition.COMPARABLE } ?: return null,
                source = source,
                reference = o.string("reference"),
                contradicts = o.string("contredit"),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The sheet of a person and of a party (`ppf-decider-reel/1`)

/** Where a candidacy stands; the identifiers are those of the files. */
enum class CandidacyStatus(val id: String, val label: String) {
    DECLARED("candidat-declare", "Candidature déclarée"),
    MENTIONED("candidature-evoquee", "Candidature évoquée"),
    WITHDRAWN("retire", "Candidature retirée");

    companion object {
        fun fromId(id: String?): CandidacyStatus? = entries.firstOrNull { it.id == id }
    }
}

data class Candidacy(val status: CandidacyStatus, val declaredOn: CivilDate?, val label: String?, val sources: List<SourceRef>)

data class PartyRef(val slug: String, val name: String)

/** What was read of the programme: its points when ten at least were found, and what the team says of the rest. */
data class Programme(
    val statusId: String,
    val note: String?,
    val points: List<ProgrammePoint>,
    /** Every measure of the programme, by common theme and sub-theme (`programme.mesures`); empty until integrated. */
    val measures: List<ProgrammeMeasure> = emptyList(),
    /** How many measures of the file were left out because they are not well formed (no source, unknown theme…). */
    val refusedMeasures: Int = 0,
) {
    /** D-246: « en 10 points minimum ». */
    val complete: Boolean get() = points.size >= MIN_POINTS

    companion object {
        const val MIN_POINTS: Int = 10
    }
}

/** The public ballot of a vote, as the open data of the assembly give it. */
data class Ballot(val assembly: String?, val number: Int?, val subject: String?, val result: String?, val url: String?)

/**
 * One act of the sheet of a person: every position, also « autre » and « non déduite », and a date that may be
 * unknown ([datePrecision] then says what is known).
 */
data class PersonAct(
    val id: String,
    val measure: String?,
    val kind: ActKind,
    val date: ActDate?,
    val datePrecision: String?,
    val position: ActPosition,
    val quote: String?,
    val description: String?,
    val context: String?,
    val nuance: String?,
    /** What was voted in the ballot (« pour », « contre », « abstention »): never a position on the measure by itself. */
    val vote: String?,
    val ballot: Ballot?,
    val source: SourceRef,
)

/** A statement contradicted by a fact published by someone else: both are shown, with the source of the check. */
data class ContradictedStatement(
    val date: ActDate?,
    val quote: String,
    val context: String?,
    val fact: String,
    val checkedBy: String?,
    val source: SourceRef,
)

data class JusticeStep(val date: ActDate?, val court: String?, val description: String, val official: Boolean, val source: SourceRef?)

/** One case: what it is, where the procedure stands, whether the decision is final, and its steps. */
data class JusticeCase(
    val title: String,
    val statusId: String,
    val final: Boolean,
    val presumption: String?,
    val steps: List<JusticeStep>,
    /** What the case is about (`probite`, `violences`, `vss`, `diffamation`, `autre`), when the file says it. */
    val domain: String? = null,
    /** What is alleged, in neutral words: never more than the source says. */
    val alleged: String? = null,
) {
    val statusLabel: String get() = STATUS_LABELS[statusId] ?: statusId.replace('-', ' ').replaceFirstChar { it.uppercase() }

    companion object {
        /** The words of the procedure (method M17): where it stands, never a judgment of ours. */
        val STATUS_LABELS: Map<String, String> = mapOf(
            "enquete-en-cours" to "Enquête en cours",
            "mise-en-examen" to "Mise en examen",
            "temoin-assiste" to "Témoin assisté",
            "renvoi-devant-le-tribunal" to "Renvoi devant le tribunal",
            "proces-en-cours" to "Procès en cours",
            "condamnation-en-premiere-instance" to "Condamnation en première instance, non définitive",
            "appel-en-cours" to "Appel en cours",
            "pourvoi-en-cassation-en-cours" to "Pourvoi en cassation en cours",
            "immunite-non-levee" to "Immunité non levée",
            "relaxe" to "Relaxe",
            "non-lieu" to "Non-lieu",
            "classement-sans-suite" to "Classement sans suite",
            "condamnation-definitive" to "Condamnation définitive",
        )
    }
}

class PersonSheet(
    val slug: String,
    val name: String,
    val consultedOn: CivilDate?,
    val candidacy: Candidacy,
    val party: PartyRef?,
    val programme: Programme,
    val acts: List<PersonAct>,
    val contradictedStatements: List<ContradictedStatement>,
    val justice: List<JusticeCase>,
    val justiceNote: String?,
    val unverified: List<String>,
    /** The optional parts of the sheet (`docs/FORMATS.md`, « Champs facultatifs des fiches »): each absent one shows nothing. */
    val details: PersonDetails = PersonDetails.NONE,
) {
    /** The letter of the avatar: no photo is stored. */
    val initial: String get() = name.trim().take(1).uppercase()
}

class PartyMember(val slug: String, val name: String, val status: CandidacyStatus?, val role: String? = null)

class PartySheet(
    val slug: String,
    val name: String,
    val members: List<PartyMember>,
    val sources: List<SourceRef>,
    /** The optional parts of the sheet: each absent one shows nothing. */
    val details: PartyDetails = PartyDetails.NONE,
)

/** A file of the directory that was refused, and why: it is never shown half read. */
data class RefusedFile(val file: String, val reason: String)

/** The directory could not be read at all: the server says so rather than serve something else in its place. */
class DeciderDataException(message: String) : Exception(message)

/**
 * Everything the pages of the candidates show: the persons in the order of the index (alphabetical, never
 * ranked), the parties, the acts by measure, and what was refused while reading.
 */
class DeciderData(
    val persons: List<PersonSheet>,
    val parties: List<PartySheet>,
    val acts: ActsCatalog,
    /** The exact proposition each measure is about, by measure, when `mesures.json` gives it. */
    val propositions: Map<String, String>,
    val dataDate: CivilDate?,
    val isExample: Boolean,
    val refused: List<RefusedFile> = emptyList(),
    /** The themes and sub-themes common to every programme (`themes_programme` of `mesures.json`). */
    val programmeThemes: ProgrammeThemes = ProgrammeThemes.EMPTY,
) {
    private val bySlug = persons.associateBy { it.slug }

    fun person(slug: String?): PersonSheet? = bySlug[slug]

    fun party(slug: String?): PartySheet? = parties.firstOrNull { it.slug == slug }

    /** The persons of [slugs], in the order of the index whatever the order asked. */
    fun selection(slugs: Collection<String>): List<PersonSheet> = persons.filter { it.slug in slugs }

    /** The persons the comparator offers: those who have declared, the others stay on their sheet. */
    val comparable: List<PersonSheet> get() = persons.filter { it.candidacy.status == CandidacyStatus.DECLARED }

    fun constitutionStatus(person: PersonSheet): ConstitutionStatus = ConstitutionStatus.of(acts.outreach[person.slug])

    /** The programme of the sheet, else the points of the file of the acts. */
    fun programmePoints(person: PersonSheet): List<ProgrammePoint> = person.programme.points.ifEmpty { acts.programmes[person.slug].orEmpty() }

    /** The acts of the sheet of [person] on [measure] the comparator cannot count (other proposal, no position deduced, unknown date). */
    fun uncountedActs(person: PersonSheet, measure: ActMeasure): List<PersonAct> {
        val counted = acts.record(person.slug, measure).acts.map { it.id }.toSet()
        return person.acts.filter { it.measure == measure.id && it.id !in counted && (!it.position.takesSide && it.position != ActPosition.ABSTENTION || it.date == null) }
    }

    companion object {
        const val SCHEMA: String = "ppf-decider-reel/1"

        /**
         * No sheet at all: what the site shows when the server names no directory of data. Never fictional persons
         * in their place: the fictional set is read by the tests only (content/tests/decider-reel).
         */
        val EMPTY: DeciderData = DeciderData(emptyList(), emptyList(), ActsCatalog.EMPTY, emptyMap(), null, isExample = false)

        /** The name of the environment variable that gives the directory of the data. */
        const val DIRECTORY_VARIABLE: String = "PPF_DECIDER_DATA_DIR"

        /**
         * Reads the data from [file], which gives the text of a file of the directory by its name (`index.json`,
         * `actes.json`, `mesures.json`, `personnes/<slug>.json`, `partis/<slug>.json`), or null when there is none.
         * The site reads a directory (web, `DeciderDataFiles.kt`), the application the package of the server
         * ([DeciderDataPackage]): the same rules for both. Refuses the whole data when the index or the acts cannot
         * be read ([DeciderDataException]); a sheet that cannot be read is refused alone and listed in [refused].
         */
        fun parse(file: (String) -> String?): DeciderData = read(file)

        private fun read(file: (String) -> String?): DeciderData {
            val index = file("index.json")?.let(::parseObject) ?: throw DeciderDataException("index.json est absent ou n’est pas un objet JSON.")
            if (index.string("schema") != SCHEMA) throw DeciderDataException("index.json : schéma inconnu (attendu : $SCHEMA).")
            val acts = file("actes.json")?.let(ActsCatalog::parse) ?: throw DeciderDataException("actes.json est absent ou n’est pas au format ${ActsCatalog.FORMAT}.")
            val refused = mutableListOf<RefusedFile>()
            val measuresFile = file("mesures.json")?.let(::parseObject)
            val themes = ProgrammeThemes.read(measuresFile)
            val persons = index.objects("personnes").mapNotNull { entry ->
                val name = entry.string("fichier") ?: return@mapNotNull null
                sheet(name, file, refused) { person(it, themes) }
            }
            val parties = index.objects("partis").mapNotNull { entry ->
                val name = entry.string("fichier") ?: return@mapNotNull null
                sheet(name, file, refused) { party(it) }
            }
            val propositions = measuresFile?.objects("mesures").orEmpty()
                .mapNotNull { m -> m.string("id")?.let { id -> m.string("proposition")?.let { id to it } } }.toMap()
            return DeciderData(
                persons = persons.distinctBy { it.slug },
                parties = parties.distinctBy { it.slug },
                acts = acts,
                propositions = propositions,
                dataDate = CivilDate.parseIso(index.string("consulte_le")),
                isExample = acts.isExample,
                refused = refused,
                programmeThemes = themes,
            )
        }

        private fun <T> sheet(name: String, file: (String) -> String?, refused: MutableList<RefusedFile>, parse: (JsonObject) -> T?): T? {
            val text = file(name) ?: run { refused += RefusedFile(name, "fichier absent"); return null }
            val root = parseObject(text) ?: run { refused += RefusedFile(name, "ce n’est pas un objet JSON"); return null }
            if (root.string("schema") != SCHEMA) { refused += RefusedFile(name, "schéma inconnu"); return null }
            return parse(root) ?: run { refused += RefusedFile(name, "champ obligatoire absent (slug, nom ou candidature)"); null }
        }

        private fun person(o: JsonObject, themes: ProgrammeThemes): PersonSheet? {
            val slug = o.string("slug")?.takeIf(::isSlug) ?: return null
            val candidature = o["candidature"] as? JsonObject ?: return null
            val programme = o["programme"] as? JsonObject
            val (measures, refusedMeasures) = themes.measures(programme)
            return PersonSheet(
                slug = slug,
                name = o.string("nom") ?: return null,
                consultedOn = CivilDate.parseIso(o.string("consulte_le")),
                candidacy = Candidacy(
                    status = CandidacyStatus.fromId(candidature.string("statut")) ?: return null,
                    declaredOn = CivilDate.parseIso(candidature.string("declaree_le")),
                    label = candidature.string("etiquette"),
                    sources = candidature.objects("sources").mapNotNull(::source),
                ),
                party = (o["parti"] as? JsonObject)?.let { p -> p.string("slug")?.takeIf(::isSlug)?.let { s -> p.string("nom")?.let { PartyRef(s, it) } } },
                programme = Programme(
                    statusId = programme?.string("statut") ?: "non-releve",
                    note = programme?.string("note"),
                    points = programme?.objects("points").orEmpty().mapNotNull { p ->
                        val source = (p["source"] as? JsonObject)?.let(::source) ?: return@mapNotNull null
                        ProgrammePoint(p.string("resume") ?: p.string("titre") ?: return@mapNotNull null, p.string("detail"), p.string("citation")?.takeIf { it.length <= ActsCatalog.MAX_QUOTE }, p.string("theme"), source)
                    },
                    measures = measures,
                    refusedMeasures = refusedMeasures,
                ),
                acts = o.objects("actes").mapNotNull(::personAct),
                contradictedStatements = o.objects("declarations_contredites_par_des_faits").mapNotNull { d ->
                    val statement = d["declaration"] as? JsonObject ?: return@mapNotNull null
                    val fact = d["fait"] as? JsonObject ?: return@mapNotNull null
                    ContradictedStatement(
                        date = ActDate.parse(statement.string("date")),
                        quote = statement.string("citation")?.takeIf { it.length <= ActsCatalog.MAX_QUOTE } ?: return@mapNotNull null,
                        context = statement.string("contexte"),
                        fact = fact.string("description") ?: return@mapNotNull null,
                        checkedBy = fact.string("auteur_de_la_verification"),
                        source = (d["source"] as? JsonObject)?.let(::source) ?: return@mapNotNull null,
                    )
                },
                justice = o.objects("justice").mapNotNull { j ->
                    JusticeCase(
                        domain = j.string("domaine"),
                        alleged = j.string("faits"),
                        title = j.string("affaire") ?: return@mapNotNull null,
                        statusId = j.string("statut") ?: return@mapNotNull null,
                        final = (j["definitive"] as? JsonPrimitive)?.booleanOrNull ?: false,
                        presumption = j.string("presomption_innocence"),
                        steps = j.objects("etapes").mapNotNull { s ->
                            JusticeStep(
                                date = ActDate.parse(s.string("date")),
                                court = s.string("instance"),
                                description = s.string("description") ?: return@mapNotNull null,
                                official = (s["source_officielle"] as? JsonPrimitive)?.booleanOrNull ?: false,
                                source = (s["source"] as? JsonObject)?.let(::source),
                            )
                            // A step of a procedure is only shown with the page that establishes it.
                        }.filter { it.source != null },
                    )
                },
                justiceNote = o.string("justice_note"),
                unverified = (o["non_verifie"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content?.trim()?.takeIf { s -> s.isNotEmpty() } },
                details = PersonDetails.read(o),
            )
        }

        private fun personAct(o: JsonObject): PersonAct? {
            val quote = o.string("citation")?.takeIf { it.length <= ActsCatalog.MAX_QUOTE }
            val description = o.string("description")
            if (quote == null && description == null) return null
            val ballot = (o["scrutin"] as? JsonObject)?.let { s ->
                Ballot(s.string("assemblee"), (s["numero"] as? JsonPrimitive)?.intOrNull, s.string("objet"), s.string("resultat"), s.string("url")?.takeIf(::isWebAddress))
            }
            return PersonAct(
                id = o.string("id") ?: return null,
                measure = o.string("mesure"),
                kind = ActKind.fromId(o.string("type")) ?: return null,
                date = ActDate.parse(o.string("date")),
                datePrecision = o.string("date_precision"),
                position = ActPosition.fromId(o.string("position")) ?: return null,
                quote = quote,
                description = description,
                context = o.string("contexte"),
                nuance = o.string("nuance"),
                vote = o.string("vote"),
                ballot = ballot,
                source = (o["source"] as? JsonObject)?.let(::source) ?: return null,
            )
        }

        private fun party(o: JsonObject): PartySheet? = PartySheet(
            slug = o.string("slug")?.takeIf(::isSlug) ?: return null,
            name = o.string("nom") ?: return null,
            members = o.objects("personnes").mapNotNull { m ->
                PartyMember(m.string("slug")?.takeIf(::isSlug) ?: return@mapNotNull null, m.string("nom") ?: return@mapNotNull null, CandidacyStatus.fromId(m.string("statut")), m.string("fonction"))
            },
            sources = o.objects("sources").mapNotNull(::source),
            details = PartyDetails.read(o),
        )

        private fun source(s: JsonObject): SourceRef? = sheetSource(s)
    }
}

private val JSON = Json { ignoreUnknownKeys = true }

/** The source of a sheet: `editeur`, `titre`, `url`, `consulte_le`, `page`. Only a web address is kept. */
internal fun sheetSource(s: JsonObject): SourceRef? {
    val url = s.string("url")?.takeIf(::isWebAddress) ?: return null
    val title = s.string("titre") ?: s.string("editeur") ?: return null
    return SourceRef(title, url, s.string("editeur"), CivilDate.parseIso(s.string("consulte_le")), s.string("page"))
}

private fun parseObject(text: String): JsonObject? = runCatching { JSON.parseToJsonElement(text) }.getOrNull() as? JsonObject

/** Only web addresses are followed (no javascript:, data:, file:), without spaces or control characters. */
internal fun isWebAddress(value: String): Boolean =
    (value.startsWith("https://") || value.startsWith("http://")) && value.length > 8 && value.none { it.isWhitespace() || it.isISOControl() }

/** An identifier that is safe in an address: lower-case letters, digits and hyphens. */
internal fun isSlug(value: String): Boolean = value.isNotEmpty() && value.length <= 120 && value.all { it in 'a'..'z' || it in '0'..'9' || it == '-' }

internal fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }

internal fun JsonObject.objects(key: String): List<JsonObject> = (this[key] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
