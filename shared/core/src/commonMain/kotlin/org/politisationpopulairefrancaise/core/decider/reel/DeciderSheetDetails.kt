package org.politisationpopulairefrancaise.core.decider.reel

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/*
 * The optional parts of the sheets of persons and parties (`docs/FORMATS.md`, « Champs facultatifs des fiches »):
 * leaders and their dates, bodies, elected members, accounts and public funding, career and mandates, declarations
 * to the HATVP, campaign accounts. Every part is optional and every line of a part needs its source (method M17):
 * a line without the fields it needs or without a source that can be opened is left out, never shown half checked.
 * An absent part is an empty list or null, and the screens show nothing for it: never an empty box.
 */

/** One step of a career: a mandate, a function in government or in a party, a profession. */
data class CareerStep(
    val title: String,
    /** `mandat`, `gouvernement`, `parti`, `profession` or `autre`: chooses nothing but the order of the words. */
    val kind: String?,
    val place: String?,
    val start: ActDate?,
    val end: ActDate?,
    val current: Boolean,
    val source: SourceRef,
) {
    /** « depuis 2022 », « 2017 à 2022 », « mars 2020 », or null when the source gives no date. */
    val period: String?
        get() = when {
            start != null && end != null -> "${start.toFrench()} à ${end.toFrench()}"
            start != null && current -> "depuis ${start.toFrench()}"
            start != null -> start.toFrench()
            end != null -> "jusqu’à ${end.toFrench()}"
            else -> null
        }
}

/** A declaration published by the Haute Autorité pour la transparence de la vie publique. */
data class HatvpDeclaration(
    /** `interets`, `patrimoine`, `patrimoine-fin-de-mandat`, `interets-et-activites` or another word of the file. */
    val kind: String,
    val title: String?,
    val mandate: String?,
    val filedOn: ActDate?,
    val publishedOn: ActDate?,
    val source: SourceRef,
) {
    val kindLabel: String get() = title ?: KINDS[kind] ?: kind.replace('-', ' ').replaceFirstChar { it.uppercase() }

    companion object {
        val KINDS: Map<String, String> = mapOf(
            "interets" to "Déclaration d’intérêts",
            "interets-et-activites" to "Déclaration d’intérêts et d’activités",
            "patrimoine" to "Déclaration de situation patrimoniale",
            "patrimoine-fin-de-mandat" to "Déclaration de patrimoine de fin de mandat",
        )
    }
}

/** The accounts of a campaign, as the Commission nationale des comptes de campagne decided on them. */
data class CampaignAccount(
    val election: String,
    val year: Int?,
    val spentEuros: Long?,
    val refundEuros: Long?,
    /** `approuve`, `approuve-apres-reformation`, `rejete`, `en-cours`, or null. */
    val decision: String?,
    val source: SourceRef,
) {
    val decisionLabel: String? get() = decision?.let { DECISIONS[it] ?: it.replace('-', ' ').replaceFirstChar { c -> c.uppercase() } }

    companion object {
        val DECISIONS: Map<String, String> = mapOf(
            "approuve" to "Compte approuvé",
            "approuve-apres-reformation" to "Compte approuvé après réformation",
            "rejete" to "Compte rejeté",
            "en-cours" to "Examen en cours",
        )
    }
}

/**
 * The official result of the person at one round of a past election (Conseil constitutionnel for the presidential
 * elections, ministère de l'Intérieur for the others): the figures as published, never a rank.
 */
data class ElectionResult(
    /** « Élection présidentielle de 2022 », « Élections législatives ». */
    val election: String,
    /** The day of the round. */
    val date: ActDate,
    val round: Int?,
    /** The constituency, the list or the town, when the election has one. */
    val territory: String?,
    val votes: Long?,
    /** The share of the votes cast, as written by the file (« 23,15 »), without the sign. */
    val share: String?,
    /** What the round gave, in the words of the file (« élue », « qualifié pour le second tour », « liste : 3 sièges »). */
    val outcome: String?,
    val source: SourceRef,
) {
    val title: String get() = listOfNotNull(election, round?.let { if (it == 1) "1er tour" else "${it}e tour" }).joinToString(", ")
}

/**
 * A voting-intention poll published for the election, as its notice at the Commission des sondages describes it: who
 * made it, for whom, when and with how many people. Never a figure of the poll, an average or a rank here.
 */
data class PublishedPoll(
    val institute: String,
    val sponsor: String?,
    val fieldworkStart: ActDate?,
    val fieldworkEnd: ActDate,
    /** The number of people interviewed, as the notice gives it. */
    val sample: Long?,
    /** The number of the notice at the Commission des sondages. */
    val notice: String?,
    val source: SourceRef,
) {
    /** « du 12 novembre 2026 au 13 novembre 2026 », or the last day alone. */
    val fieldwork: String
        get() = fieldworkStart?.takeIf { it != fieldworkEnd }?.let { "du ${it.toFrench()} au ${fieldworkEnd.toFrench()}" } ?: fieldworkEnd.toFrench()
}

/** An article of the press about the person: its title, its medium, its date and its address, never its text. */
data class PressArticle(val title: String, val medium: String, val date: ActDate?, val url: String) {
    val source: SourceRef get() = SourceRef(title, url, medium)
}

/** The optional parts of the sheet of a person. */
data class PersonDetails(
    /** The main function today, in one line (« Député de la Somme »). */
    val function: String? = null,
    val website: String? = null,
    val career: List<CareerStep> = emptyList(),
    val hatvp: List<HatvpDeclaration> = emptyList(),
    val campaignAccounts: List<CampaignAccount> = emptyList(),
    /** The results at past elections, the latest first. */
    val electionResults: List<ElectionResult> = emptyList(),
    /** The polls published for the election that name the person, the latest first. */
    val polls: List<PublishedPoll> = emptyList(),
    /** What the list of polls covers and what it leaves out, written by the file. */
    val pollsNote: String? = null,
    /** The press review, the latest first. */
    val press: List<PressArticle> = emptyList(),
) {
    /** The functions held today, the most recent first. */
    val currentSteps: List<CareerStep> get() = career.filter { it.current }

    /** The line under the name: the function of the file, else the first current step of the career. */
    val headline: String? get() = function ?: currentSteps.firstOrNull()?.let { step -> listOfNotNull(step.title, step.place).joinToString(", ") }

    companion object {
        val NONE = PersonDetails()

        internal fun read(o: JsonObject): PersonDetails = PersonDetails(
            function = o.string("fonction"),
            website = o.string("site_officiel")?.takeIf(::isWebAddress),
            career = o.objects("parcours").mapNotNull { p ->
                val end = ActDate.parse(p.string("fin"))
                // Held today only when the file says so: never deduced from a missing end.
                CareerStep(
                    title = p.string("fonction") ?: return@mapNotNull null,
                    kind = p.string("type"),
                    place = p.string("lieu"),
                    start = ActDate.parse(p.string("debut")),
                    end = end,
                    current = p.boolean("en_cours") == true && end == null,
                    source = sourceOf(p) ?: return@mapNotNull null,
                )
            }.sortedWith(compareByDescending<CareerStep> { it.current }.thenByDescending { it.start ?: it.end }),
            hatvp = o.objects("declarations_hatvp").mapNotNull { d ->
                HatvpDeclaration(
                    kind = d.string("type") ?: return@mapNotNull null,
                    title = d.string("titre"),
                    mandate = d.string("mandat"),
                    filedOn = ActDate.parse(d.string("deposee_le")),
                    publishedOn = ActDate.parse(d.string("publiee_le")),
                    source = sourceOf(d) ?: return@mapNotNull null,
                )
            }.sortedByDescending { it.publishedOn ?: it.filedOn },
            campaignAccounts = o.objects("comptes_campagne").mapNotNull { c ->
                CampaignAccount(
                    election = c.string("election") ?: return@mapNotNull null,
                    year = c.int("annee"),
                    spentEuros = c.euros("depenses_euros"),
                    refundEuros = c.euros("remboursement_euros"),
                    decision = c.string("decision"),
                    source = sourceOf(c) ?: return@mapNotNull null,
                )
            }.sortedByDescending { it.year },
            electionResults = o.objects("resultats_elections").mapNotNull { r ->
                ElectionResult(
                    election = r.string("election") ?: return@mapNotNull null,
                    date = ActDate.parse(r.string("date")) ?: return@mapNotNull null,
                    round = r.int("tour")?.takeIf { it in 1..3 },
                    territory = r.string("territoire"),
                    votes = r.euros("voix"),
                    share = r.string("pourcentage")?.takeIf { s -> s.length <= 8 && s.all { it.isDigit() || it == ',' || it == '.' } },
                    outcome = r.string("issue"),
                    source = sourceOf(r) ?: return@mapNotNull null,
                )
            }.sortedWith(compareByDescending<ElectionResult> { it.date }.thenByDescending { it.round }),
            polls = o.objects("sondages").mapNotNull { s ->
                PublishedPoll(
                    institute = s.string("institut") ?: return@mapNotNull null,
                    sponsor = s.string("commanditaire"),
                    fieldworkStart = ActDate.parse(s.string("terrain_debut")),
                    fieldworkEnd = ActDate.parse(s.string("terrain_fin")) ?: return@mapNotNull null,
                    sample = s.euros("echantillon")?.takeIf { it > 0 },
                    notice = s.string("notice"),
                    source = sourceOf(s) ?: return@mapNotNull null,
                )
            }.sortedByDescending { it.fieldworkEnd },
            pollsNote = o.string("sondages_note"),
            press = o.objects("revue_de_presse").mapNotNull { a ->
                PressArticle(
                    title = a.string("titre") ?: return@mapNotNull null,
                    medium = a.string("media") ?: return@mapNotNull null,
                    date = ActDate.parse(a.string("date")),
                    url = a.string("url")?.takeIf(::isWebAddress) ?: return@mapNotNull null,
                )
            }.distinctBy { it.url }.sortedByDescending { it.date },
        )
    }
}

/** A leader of a party, today ([until] null) or before. */
data class PartyLeader(val name: String, val slug: String?, val role: String, val since: ActDate?, val until: ActDate?, val source: SourceRef) {
    val current: Boolean get() = until == null

    val period: String?
        get() = when {
            since != null && until != null -> "${since.toFrench()} à ${until.toFrench()}"
            since != null -> "depuis ${since.toFrench()}"
            until != null -> "jusqu’à ${until.toFrench()}"
            else -> null
        }
}

/** A body of a party (bureau national, conseil national…), with what it does in a few words. */
data class PartyBody(val name: String, val role: String?, val source: SourceRef?)

/** How many members of a party hold a kind of mandate, on a day. */
data class ElectedCount(val mandate: String, val count: Int, val on: ActDate?, val group: String?, val source: SourceRef)

/** The accounts of one year, as filed with the Commission nationale des comptes de campagne et des financements politiques. */
data class PartyFinances(
    val year: Int,
    val publicFundingEuros: Long?,
    val incomeEuros: Long?,
    val spendingEuros: Long?,
    val donationsEuros: Long?,
    val membershipEuros: Long?,
    val source: SourceRef,
)

/** The optional parts of the sheet of a party. */
data class PartyDetails(
    val acronym: String? = null,
    val foundedOn: ActDate? = null,
    val presentation: String? = null,
    val website: String? = null,
    val leaders: List<PartyLeader> = emptyList(),
    val bodies: List<PartyBody> = emptyList(),
    val elected: List<ElectedCount> = emptyList(),
    val finances: List<PartyFinances> = emptyList(),
) {
    val currentLeaders: List<PartyLeader> get() = leaders.filter { it.current }
    val formerLeaders: List<PartyLeader> get() = leaders.filterNot { it.current }

    companion object {
        val NONE = PartyDetails()

        internal fun read(o: JsonObject): PartyDetails = PartyDetails(
            acronym = o.string("sigle"),
            foundedOn = ActDate.parse(o.string("fonde_le")),
            presentation = o.string("presentation"),
            website = o.string("site_officiel")?.takeIf(::isWebAddress),
            leaders = o.objects("dirigeants").mapNotNull { d ->
                PartyLeader(
                    name = d.string("nom") ?: return@mapNotNull null,
                    slug = d.string("slug")?.takeIf(::isSlug),
                    role = d.string("fonction") ?: return@mapNotNull null,
                    since = ActDate.parse(d.string("depuis")),
                    until = ActDate.parse(d.string("jusqu_a")),
                    source = sourceOf(d) ?: return@mapNotNull null,
                )
            }.sortedWith(compareByDescending<PartyLeader> { it.current }.thenByDescending { it.since }),
            bodies = o.objects("instances").mapNotNull { b -> PartyBody(b.string("nom") ?: return@mapNotNull null, b.string("role"), sourceOf(b)) },
            elected = o.objects("elus").mapNotNull { e ->
                ElectedCount(
                    mandate = e.string("mandat") ?: return@mapNotNull null,
                    count = e.int("nombre")?.takeIf { it >= 0 } ?: return@mapNotNull null,
                    on = ActDate.parse(e.string("au")),
                    group = e.string("groupe"),
                    source = sourceOf(e) ?: return@mapNotNull null,
                )
            },
            finances = o.objects("finances").mapNotNull { f ->
                val amounts = listOf("aide_publique_euros", "recettes_euros", "depenses_euros", "dons_euros", "cotisations_euros").map { f.euros(it) }
                if (amounts.all { it == null }) return@mapNotNull null
                PartyFinances(
                    year = f.int("annee") ?: return@mapNotNull null,
                    publicFundingEuros = amounts[0],
                    incomeEuros = amounts[1],
                    spendingEuros = amounts[2],
                    donationsEuros = amounts[3],
                    membershipEuros = amounts[4],
                    source = sourceOf(f) ?: return@mapNotNull null,
                )
            }.sortedByDescending { it.year },
        )
    }
}

/** The sources of a part, without the same address twice, in the order met: shown together at the end of the part. */
fun groupedSources(vararg sources: SourceRef?): List<SourceRef> = sources.filterNotNull().distinctBy { it.url }

fun groupedSources(sources: Iterable<SourceRef?>): List<SourceRef> = sources.filterNotNull().distinctBy { it.url }

/** « 1 234 567 € », with narrow no-break spaces, never rounded. */
fun eurosText(amount: Long): String = numberText(amount) + "\u00A0€"

/** « 1 234 567 », with narrow no-break spaces between the groups of three digits. */
fun numberText(value: Long): String {
    val digits = kotlin.math.abs(value).toString().reversed().chunked(3).joinToString("\u202F").reversed()
    return (if (value < 0) "−" else "") + digits
}

/** The source of a line: `source` (one object) or the first readable one of `sources`. */
private fun sourceOf(o: JsonObject): SourceRef? =
    (o["source"] as? JsonObject)?.let(::sheetSource) ?: o.objects("sources").firstNotNullOfOrNull(::sheetSource)

private fun JsonObject.boolean(key: String): Boolean? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull

private fun JsonObject.int(key: String): Int? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull?.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt()

/** An amount in whole euros; a negative amount is refused (none of these amounts can be). */
private fun JsonObject.euros(key: String): Long? = (this[key] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull?.takeIf { it >= 0 }

/** The search of the real sheets: by name, acronym, function or party, without accents nor capitals, in the order of the index. */
object DeciderSearch {
    fun parties(data: DeciderData, query: String): List<PartySheet> {
        val asked = org.politisationpopulairefrancaise.core.text.FrenchText.fold(query)
        if (asked.isEmpty()) return emptyList()
        return data.parties.filter { party -> listOfNotNull(party.name, party.details.acronym).any { matches(it, asked) } }
    }

    fun persons(data: DeciderData, query: String): List<PersonSheet> {
        val asked = org.politisationpopulairefrancaise.core.text.FrenchText.fold(query)
        if (asked.isEmpty()) return emptyList()
        return data.persons.filter { person -> listOfNotNull(person.name, person.details.headline, person.party?.name).any { matches(it, asked) } }
    }

    private fun matches(text: String, asked: String): Boolean = org.politisationpopulairefrancaise.core.text.FrenchText.fold(text.replace("[EXEMPLE]", "")).contains(asked)
}
