package org.politisationpopulairefrancaise.ui.agir.calls

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.core.agir.calls.CallFields
import org.politisationpopulairefrancaise.core.agir.calls.CallSlots
import org.politisationpopulairefrancaise.core.agir.calls.CallType
import org.politisationpopulairefrancaise.core.agir.calls.ParisTime
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.resources.*

/*
 * What the decluttered card and page of a call show on top of the signed call (D-245): the colour
 * of its meaning, its key figures, and, for the bundled examples only, what the model of a call
 * does not carry yet (a count of participants, the collectifs in support, a kitty, the latest
 * news). Nothing here is stored or sent: the figures of the examples are invented, like the
 * examples themselves, and a real call shows only what its signed event says. No public counter
 * of answers exists while the anonymous counting method is not decided.
 */

/** Red for strikes, demonstrations and blockades; green for mutual aid, support and donations; blue for the rest. */
fun callMeaning(type: CallType): PpfMeaning = when (type) {
    CallType.MANIFESTER, CallType.GREVE, CallType.BLOQUER -> PpfMeaning.URGENT
    CallType.SOUTENIR, CallType.COLLECTE, CallType.BENEVOLES -> PpfMeaning.SUPPORT
    else -> PpfMeaning.POLITICS
}

/** A kitty tied to a call (a strike fund, a collection): what is gathered against its goal, in euros. */
data class CallKitty(val label: String, val current: Long, val goal: Long) {
    val fraction: Float get() = if (goal <= 0) 0f else (current.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val percent: Int get() = (fraction * 100).toInt()
}

/** A piece of news of a call: its title and when it was posted, in words. */
data class CallNews(val title: String, val whenLabel: String)

/** What a call may show beyond its signed event. Every field is optional: a call without any shows none. */
data class CallExtras(
    /** How many people answered, when a count exists. */
    val participants: Long? = null,
    /** The collectifs in support, by name. */
    val collectives: List<String> = emptyList(),
    /** The verified organisations in support, by name. */
    val organisations: List<String> = emptyList(),
    val kitty: CallKitty? = null,
    /** Other figures proper to this call: the number, then what it counts (« 6 », « hôpitaux »). */
    val figures: List<Pair<String, String>> = emptyList(),
    val news: List<CallNews> = emptyList(),
    /** The organiser is a verified organisation. */
    val organiserVerified: Boolean = false,
)

/** The extras of the bundled example calls, by slug. Invented, like the examples themselves. */
internal object ExampleCallExtras {
    const val STRIKE: String = "greve-hopitaux-lyon"

    private val strikeCollectives = listOf(
        "Collectif fictif des usagers de l’hôpital",
        "Soignants en colère (exemple)",
        "Riverains des Deux-Rives (exemple)",
        "Assemblée fictive du 7e",
        "Mères solidaires (exemple)",
        "Collectif fictif des internes",
        "Étudiants infirmiers (exemple)",
        "Retraités solidaires (exemple)",
        "Collectif fictif des aides-soignantes",
        "Parents d’élèves du 8e (exemple)",
        "Cantine solidaire (exemple)",
        "Collectif fictif des brancardiers",
        "Voisins de la Croix-Rousse (exemple)",
        "Collectif fictif du covoiturage",
        "Jeunes du quartier (exemple)",
        "Collectif fictif des sages-femmes",
        "Usagers des urgences (exemple)",
        "Collectif fictif des agents d’entretien",
    )

    private val all: Map<String, CallExtras> = mapOf(
        STRIKE to CallExtras(
            participants = 3_482,
            collectives = strikeCollectives,
            organisations = listOf("Syndicat fictif des soignants", "Union locale fictive", "Association fictive des patients"),
            kitty = CallKitty("caisse de grève", current = 42_300, goal = 60_000),
            figures = listOf("6" to "hôpitaux"),
            news = listOf(
                CallNews("Le préavis est déposé", "5 novembre, 18 h 12"),
                CallNews("Assemblée générale chaque matin à 7 h devant l’hôpital fictif des Deux-Rives", "4 novembre"),
                CallNews("La direction propose une rencontre, sans date pour l’instant", "3 novembre"),
            ),
            organiserVerified = true,
        ),
        // The figures and the news below follow the long texts of the examples (hand-over of the contents session, 15 December 2026).
        "marche-hopital-proximite" to CallExtras(
            participants = 1_240,
            collectives = listOf("Collectif fictif des usagers", "Parents fictifs du canton", "Commerçants solidaires (exemple)"),
            figures = listOf("14" to "communes en soutien", "2,4 km" to "de parcours"),
            news = listOf(
                CallNews("14 conseils municipaux votent une motion de soutien", "19 novembre"),
                CallNews("Les commerçants baisseront leur rideau de 14 h à 15 h", "16 novembre"),
                CallNews("La marche est déclarée", "12 novembre"),
            ),
        ),
        "assemblee-loyers-tilleuls" to CallExtras(
            participants = 38,
            figures = listOf("40" to "familles concernées"),
            news = listOf(CallNews("38 personnes ont annoncé leur venue", "10 novembre"), CallNews("Affiches posées dans les douze halls", "6 novembre")),
        ),
        "benevoles-aide-aux-devoirs" to CallExtras(
            participants = 4,
            figures = listOf("20" to "collégiens"),
            news = listOf(CallNews("Quatre personnes se sont proposées, il en manque deux", "1er décembre"), CallNews("La mairie prête une deuxième salle", "20 novembre")),
        ),
        "petition-bureau-de-poste" to CallExtras(
            participants = 742,
            figures = listOf("3" to "communes voisines"),
            news = listOf(
                CallNews("742 signatures, dont 310 sur papier", "2 décembre"),
                CallNews("Le conseil municipal vote son soutien", "25 novembre"),
                CallNews("Trois communes voisines font circuler la pétition", "18 novembre"),
            ),
        ),
        "interpeller-budget-transports-scolaires" to CallExtras(
            figures = listOf("86" to "lettres envoyées", "7" to "lignes de cars"),
            news = listOf(CallNews("86 lettres envoyées, deux réponses", "4 décembre"), CallNews("Une conseillère annonce un amendement", "28 novembre")),
        ),
        "temoins-rassemblement-mairie" to CallExtras(
            figures = listOf("23" to "témoignages", "9" to "vidéos"),
            news = listOf(CallNews("23 témoignages reçus, dont 9 vidéos", "9 novembre")),
        ),
        "soutien-salaries-cantine-centrale" to CallExtras(
            participants = 320,
            figures = listOf("9" to "écoles relais", "12" to "postes maintenus"),
        ),
        "porte-a-porte-inscription-listes" to CallExtras(
            participants = 27,
            collectives = listOf("Collectif fictif du quartier"),
            figures = listOf("40" to "places"),
            news = listOf(CallNews("27 inscrits à la formation", "14 décembre"), CallNews("Trois gardiens affichent l’annonce", "13 décembre")),
        ),
        // « information-rapport-qualite-eau » and « nettoyage-berges-dimanche » carry nothing: the plain and the empty cases.
    )

    fun of(call: Call): CallExtras? = if (call.isExample) all[call.slug] else null
}

/** The extras of [call]: those of the bundled examples; none for a real call, whose model carries none yet. */
fun callExtras(call: Call): CallExtras? = ExampleCallExtras.of(call)

/** What a key figure counts. */
enum class CallFigureKind { PARTICIPANTS, SIGNATURES, VOLUNTEERS, DONORS, COLLECTIVES, GOAL, PEOPLE_SOUGHT, SLOTS, DAYS_LEFT, CUSTOM }

/** A key figure of a call; [label] is given for [CallFigureKind.CUSTOM] only. */
data class CallFigure(val kind: CallFigureKind, val value: Long, val text: String? = null, val label: String? = null)

/**
 * The key figures of a call, by type, the most telling first: the people who answered when a
 * count exists (always first), the collectifs in support, the goal (petition, collection), the
 * people sought and the slots (volunteers), the figures proper to the call, then the days left.
 */
fun callFigures(call: Call, extras: CallExtras?, now: Long): List<CallFigure> = buildList {
    extras?.participants?.let { count ->
        val kind = when (call.type) {
            CallType.PETITION -> CallFigureKind.SIGNATURES
            CallType.BENEVOLES -> CallFigureKind.VOLUNTEERS
            CallType.COLLECTE -> CallFigureKind.DONORS
            else -> CallFigureKind.PARTICIPANTS
        }
        add(CallFigure(kind, count))
    }
    extras?.collectives?.size?.takeIf { it > 0 }?.let { add(CallFigure(CallFigureKind.COLLECTIVES, it.toLong())) }
    call.goal?.let { add(CallFigure(CallFigureKind.GOAL, it)) }
    call.fields[CallFields.PEOPLE]?.toLongOrNull()?.takeIf { it > 0 }?.let { add(CallFigure(CallFigureKind.PEOPLE_SOUGHT, it)) }
    CallSlots.read(call.event).size.takeIf { it > 0 }?.let { add(CallFigure(CallFigureKind.SLOTS, it.toLong())) }
    extras?.figures?.forEach { (value, label) -> add(CallFigure(CallFigureKind.CUSTOM, 0, text = value, label = label)) }
    val due = call.dueAt
    if (call.isOpen && due != null && due >= now) {
        val days = ParisTime.calendarDaysBetween(now, due)
        if (days > 0) add(CallFigure(CallFigureKind.DAYS_LEFT, days))
    }
}

/** A figure in words: the number as written in French, then what it counts. */
@Composable
internal fun figureWords(figure: CallFigure): Pair<String, String> {
    val quantity = figure.value.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val value = figure.text ?: frenchNumber(figure.value)
    val label = when (figure.kind) {
        CallFigureKind.PARTICIPANTS -> pluralStringResource(Res.plurals.appels_figure_participants, quantity)
        CallFigureKind.SIGNATURES -> pluralStringResource(Res.plurals.appels_figure_signatures, quantity)
        CallFigureKind.VOLUNTEERS -> pluralStringResource(Res.plurals.appels_figure_volunteers, quantity)
        CallFigureKind.DONORS -> pluralStringResource(Res.plurals.appels_figure_donors, quantity)
        CallFigureKind.COLLECTIVES -> pluralStringResource(Res.plurals.appels_figure_collectives, quantity)
        CallFigureKind.GOAL -> stringResource(Res.string.appels_figure_goal)
        CallFigureKind.PEOPLE_SOUGHT -> pluralStringResource(Res.plurals.appels_figure_people, quantity)
        CallFigureKind.SLOTS -> pluralStringResource(Res.plurals.appels_figure_slots, quantity)
        CallFigureKind.DAYS_LEFT -> pluralStringResource(Res.plurals.appels_figure_days, quantity)
        CallFigureKind.CUSTOM -> figure.label.orEmpty()
    }
    return value to label
}

/** « Faire grève · dans 3 jours », « Signer une pétition · clos »: the type, then where the call stands in time. */
@Composable
internal fun meaningText(call: Call, now: Long): String {
    val type = stringResource(typeLabelResource(call.type))
    val due = call.dueAt
    val moment = when {
        !call.isOpen -> stringResource(Res.string.appels_label_closed)
        due != null -> countdown(due, now).replaceFirstChar { it.lowercase() }
        else -> null
    }
    return listOfNotNull(type, moment).joinToString(" · ")
}

/** The title as the screens show it: the example marker after the words, as on the mockups. */
@Composable
internal fun shownTitle(call: Call): String =
    if (call.isExample) "${call.displayTitle} ${stringResource(Res.string.appels_example_mark)}" else call.displayTitle

/** Who calls: the organiser the call names, without its example marker (the title carries it). */
internal fun organiserName(call: Call): String? =
    call.fields[CallFields.ORGANIZER]?.removePrefix(Call.EXAMPLE_MARKER)?.trim()?.takeIf { it.isNotEmpty() }

/** The summary shown whole, then the long text behind « Tout lire » (D-246). */
data class CallReading(val summary: String, val fullText: String) {
    /** Minutes to read the long text, at 200 words a minute, one at least. */
    val minutes: Int get() = ((fullText.split(Regex("\\s+")).count { it.isNotBlank() } + 199) / 200).coerceAtLeast(1)
}

/**
 * What to show first and what to fold: the summary of the call, or its first paragraph when it has
 * none; then the text (the rest of it in the second case). A short call without a summary shows
 * whole, with nothing to unfold.
 */
fun callReading(call: Call): CallReading {
    val summary = call.summary
    if (summary != null) return CallReading(summary, call.text)
    val paragraphs = call.text.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
    if (call.text.length <= WHOLE_TEXT_MAX || paragraphs.size < 2) return CallReading(call.text, "")
    return CallReading(paragraphs.first(), paragraphs.drop(1).joinToString("\n\n"))
}

/** A text without a summary shorter than this shows whole. */
private const val WHOLE_TEXT_MAX: Int = 500
