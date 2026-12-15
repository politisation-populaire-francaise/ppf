package org.politisationpopulairefrancaise.core.elections.actes

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * The acts of the candidates, measure by measure (decision of the owner, 15 December 2026, D-246: « la page de
 * comparaison doit montrer, pour chaque mesure, tous les actes d'un candidat (programme, vote, discours,
 * interview) et ses contradictions »). The format of the file is described in `docs/FORMATS.md`, section
 * « Actes des candidats par mesure » (`ppf-actes/1`).
 *
 * Rules of the method M17, held here and not in the screens: an act without a source that can be opened is not
 * read at all; nothing is scored nor ranked; the only words derived are « pour », « contre », « s'est contredit »
 * and « aucune position trouvée »; the word « mensonge » is never produced.
 */

/** What kind of act it is; the identifiers are those of the file. */
enum class ActKind(val id: String) {
    /** A written programme or a platform. */
    PROGRAMME("programme"),

    /** A vote in Parliament (public ballot). */
    VOTE("vote"),

    /** A speech (meeting, tribune of an assembly). */
    SPEECH("discours"),

    /** An interview (press, radio, television). */
    INTERVIEW("interview"),

    /** Any other public and dated act (a bill signed, a decree, a public letter). */
    OTHER("autre");

    companion object {
        fun fromId(id: String?): ActKind? = entries.firstOrNull { it.id == id }
    }
}

/** What the act says about the measure. */
enum class ActPosition(val id: String) {
    FOR("pour"),
    AGAINST("contre"),

    /** An abstention in a vote: shown as such, counted neither for nor against. */
    ABSTENTION("abstention");

    companion object {
        fun fromId(id: String?): ActPosition? = entries.firstOrNull { it.id == id }
    }
}

/** The text tabs of the page « tous les actes ». */
enum class ActFilter(val id: String) {
    ALL("tout"),
    PROGRAMMES("programmes"),
    VOTES("votes"),

    /** Speeches, interviews and the other public words. */
    WORDS("paroles");

    fun accepts(kind: ActKind): Boolean = when (this) {
        ALL -> true
        PROGRAMMES -> kind == ActKind.PROGRAMME
        VOTES -> kind == ActKind.VOTE
        WORDS -> kind == ActKind.SPEECH || kind == ActKind.INTERVIEW || kind == ActKind.OTHER
    }
}

/** Where an act can be checked. */
data class ActSource(val title: String, val url: String, val consultedOn: CivilDate?)

/**
 * One act of one candidate on one measure: what it is, when, the short quotation or the neutral description, what
 * it says about the measure, and where to check it.
 *
 * @param candidate the identifier of the candidate's sheet (the last part of its address, `alex-modele`)
 * @param label the short name of the act when the kind is not enough (« Programme 2027 », « Vote à l'Assemblée »)
 * @param reference where in the source (« p. 12 », « scrutin n° 412 »)
 * @param contradicts the identifier of the earlier act of the same candidate on the same measure that this one
 *   contradicts, set by the editorial team with both sources at hand; never guessed by the application
 */
data class CandidateAct(
    val id: String,
    val candidate: String,
    val measure: String,
    val kind: ActKind,
    val label: String?,
    val date: PartialDate,
    val quote: String?,
    val description: String?,
    val position: ActPosition,
    val source: ActSource,
    val reference: String? = null,
    val contradicts: String? = null,
)

/** A theme of the measures: a text tab of the result. */
data class ActTheme(val id: String, val title: String)

/** A measure the candidates are compared on. */
data class ActMeasure(val id: String, val theme: String, val title: String)

/** What the acts of a candidate on a measure amount to, in words only. */
enum class MeasureVerdict {
    /** Every act that takes a side is for. */
    FOR,

    /** Every act that takes a side is against. */
    AGAINST,

    /** Acts for and acts against, or an act the editorial team marked as contradicting another. */
    CONTRADICTED,

    /** No act found, or none that takes a side. */
    NONE,
}

/** The acts of one candidate on one measure, the most recent first, with what they amount to. */
data class MeasureRecord(val candidate: String, val measure: ActMeasure, val acts: List<CandidateAct>) {
    val forCount: Int get() = acts.count { it.position == ActPosition.FOR }
    val againstCount: Int get() = acts.count { it.position == ActPosition.AGAINST }
    val abstentionCount: Int get() = acts.count { it.position == ActPosition.ABSTENTION }

    val verdict: MeasureVerdict
        get() = when {
            forCount > 0 && againstCount > 0 -> MeasureVerdict.CONTRADICTED
            acts.any { it.contradicts != null && contradicted(it) != null } -> MeasureVerdict.CONTRADICTED
            forCount > 0 -> MeasureVerdict.FOR
            againstCount > 0 -> MeasureVerdict.AGAINST
            else -> MeasureVerdict.NONE
        }

    /** The year of the oldest act, for « 4 actes depuis 2022 ». */
    val since: Int? get() = acts.minOfOrNull { it.date.year }

    /** The act that [act] contradicts, when it is among the acts of this candidate on this measure. */
    fun contradicted(act: CandidateAct): CandidateAct? = act.contradicts?.let { id -> acts.firstOrNull { it.id == id && it.id != act.id } }

    fun filtered(filter: ActFilter): List<CandidateAct> = acts.filter { filter.accepts(it.kind) }
}

/**
 * Every measure and every act of an election, read from one file. The candidates are never ordered here: the
 * screens keep the alphabetical order of the comparator.
 */
class ActsCatalog(
    val election: String?,
    val themes: List<ActTheme>,
    val measures: List<ActMeasure>,
    val acts: List<CandidateAct>,
    /** True when the file says its persons and acts are invented: the screens then show the [EXEMPLE] mark. */
    val isExample: Boolean = false,
) {
    private val byPair: Map<Pair<String, String>, List<CandidateAct>> = acts
        .groupBy { it.candidate to it.measure }
        .mapValues { (_, list) -> list.sortedWith(compareByDescending<CandidateAct> { it.date }.thenBy { it.id }) }

    fun measure(id: String): ActMeasure? = measures.firstOrNull { it.id == id }

    fun theme(id: String): ActTheme? = themes.firstOrNull { it.id == id }

    /** The measures of a theme, in the order of the file. */
    fun measuresOf(theme: String): List<ActMeasure> = measures.filter { it.theme == theme }

    /** The themes that have a measure at least, in the order of the file. */
    val shownThemes: List<ActTheme> get() = themes.filter { theme -> measures.any { it.theme == theme.id } }

    /** The acts of a candidate on a measure; an empty record when none was found (« aucune position trouvée »). */
    fun record(candidate: String, measure: ActMeasure): MeasureRecord = MeasureRecord(candidate, measure, byPair[candidate to measure.id].orEmpty())

    /** Every measure of a candidate with what was found, in the order of the file. */
    fun recordsOf(candidate: String): List<MeasureRecord> = measures.map { record(candidate, it) }

    /** How many acts of a candidate the editorial team marked as contradicting another, over every measure. */
    fun contradictionsOf(candidate: String): Int = recordsOf(candidate).sumOf { record -> record.acts.count { record.contradicted(it) != null } }

    companion object {
        val EMPTY = ActsCatalog(null, emptyList(), emptyList(), emptyList())

        /** The format this version reads. */
        const val FORMAT: String = "ppf-actes/1"

        /** A quotation stays short (right of quotation), as everywhere in the comparator. */
        const val MAX_QUOTE: Int = 300

        private val json = Json { ignoreUnknownKeys = true }

        /**
         * Reads a file `ppf-actes/1`; null when it is not one. Inside a file that is one, what is not well formed is
         * left out rather than shown half checked: a measure without its theme, an act without its candidate, its
         * measure, its kind, its date, its position, a text (quotation or description) or a source with a web
         * address, a quotation longer than [MAX_QUOTE]. An act that names an act to contradict that is not of the
         * same candidate on the same measure keeps its text and loses the mark.
         */
        fun parse(text: String): ActsCatalog? {
            val root = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject ?: return null
            if (root.string("format") != FORMAT) return null
            val themes = root.array("themes").mapNotNull { item ->
                val o = item as? JsonObject ?: return@mapNotNull null
                ActTheme(o.string("id") ?: return@mapNotNull null, o.string("titre") ?: return@mapNotNull null)
            }.distinctBy { it.id }
            val themeIds = themes.map { it.id }.toSet()
            val measures = root.array("mesures").mapNotNull { item ->
                val o = item as? JsonObject ?: return@mapNotNull null
                val theme = o.string("theme")?.takeIf { it in themeIds } ?: return@mapNotNull null
                ActMeasure(o.string("id") ?: return@mapNotNull null, theme, o.string("titre") ?: return@mapNotNull null)
            }.distinctBy { it.id }
            val measureIds = measures.map { it.id }.toSet()
            val read = root.array("actes").mapNotNull { item -> (item as? JsonObject)?.let { act(it, measureIds) } }.distinctBy { it.id }
            val byId = read.associateBy { it.id }
            val acts = read.map { act ->
                val other = act.contradicts?.let(byId::get)
                if (act.contradicts != null && (other == null || other.id == act.id || other.candidate != act.candidate || other.measure != act.measure)) act.copy(contradicts = null) else act
            }
            return ActsCatalog(root.string("election"), themes, measures, acts, isExample = root.string("origine") == "exemple")
        }

        private fun act(o: JsonObject, measures: Set<String>): CandidateAct? {
            val source = (o["source"] as? JsonObject)?.let { s ->
                val url = s.string("url")?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return null
                ActSource(s.string("titre") ?: return null, url, CivilDate.parseIso(s.string("consulte")))
            } ?: return null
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
                date = PartialDate.parse(o.string("date")) ?: return null,
                quote = quote,
                description = description,
                position = ActPosition.fromId(o.string("position")) ?: return null,
                source = source,
                reference = o.string("reference"),
                contradicts = o.string("contredit"),
            )
        }

        private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim()?.takeIf { it.isNotEmpty() }

        private fun JsonObject.array(key: String): List<JsonElement> = (this[key] as? JsonArray).orEmpty()
    }
}

/**
 * The answer of a candidate to the Constitution Citoyenne et Démocratique, as the block at the top of the sheet
 * says it (D-246: « signature […] affichée très visiblement (signée, refusée, contacté sans réponse, pas encore
 * contacté) »). Built from the pact published for the election; the dates are those of the contents, never guessed.
 */
sealed interface ConstitutionStatus {
    /** Signed, wholly or in part ([signed] measures out of [total]). */
    data class Signed(val on: CivilDate?, val signed: Int, val total: Int) : ConstitutionStatus {
        val partly: Boolean get() = signed < total
    }

    /** Answered and signed nothing. */
    data class Refused(val on: CivilDate?) : ConstitutionStatus

    /** The text was sent, with the reminders made since, and no answer came. */
    data class NoAnswer(val contactedOn: CivilDate?, val remindedOn: List<CivilDate>) : ConstitutionStatus

    /** The text was not sent to this candidate yet. */
    data object NotContacted : ConstitutionStatus
}
