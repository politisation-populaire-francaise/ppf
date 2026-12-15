package org.politisationpopulairefrancaise.core.elections.argent

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirTags
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.links

/*
 * The family « Argent et intérêts » of the « Élections » rubric (decision of the owner of 12 November 2026,
 * `docs/integration/elections.md`, section 10.7: « les salaires surtout, très importants, et leurs actions »).
 *
 * The rules that every type of this package follows:
 * - only what the law makes public, copied as published, with its official page and its date (code des relations
 *   entre le public et l'administration, articles L. 322-1 and L. 322-2: never altered, never distorted);
 * - the same sheet for everyone, « néant » included; no word such as « conflit », no colour, nothing put forward;
 * - never an address, anything about the spouse (not even their professional activity: decision of the owner of
 *   12 November 2026), a name of a relative, a bank account, a bank, or the name of a private donor or of a
 *   collaborator: a content that carries a field for one of them is not read at all ([MoneyFields]);
 * - never the declaration of assets of a member of Parliament or of a local elected official (loi n° 2013-907,
 *   article 26 III): [AssetDeclaration] refuses it.
 */

/** An amount in euros, kept in cents, as an official page or a declaration publishes it. */
data class Amount(val cents: Long) : Comparable<Amount> {
    /** « 7 637,39 € », « 11 463 € », « -1 200 € »: grouped by three, with a narrow no-break space. */
    fun toFrench(): String {
        val negative = cents < 0
        val absolute = if (negative) -cents else cents
        val euros = group(absolute / 100)
        val rest = absolute % 100
        val text = if (rest == 0L) euros else "$euros,${rest.toString().padStart(2, '0')}"
        return (if (negative) "-" else "") + text + " €"
    }

    override fun compareTo(other: Amount): Int = cents.compareTo(other.cents)

    companion object {
        /**
         * Reads « 7 637,39 », « 7637.39 », « 11 463 € »; with [signed], also « -1 200 ». Two decimals at most;
         * null for anything else (« environ 7 600 », « 7 637,391 »).
         */
        fun parse(text: String?, signed: Boolean = false): Amount? {
            var value = text?.trim()?.removeSuffix("€")?.removeSuffix("EUR")?.trim() ?: return null
            value = value.filterNot { it == ' ' || it == ' ' || it == ' ' }
            val negative = value.startsWith("-")
            if (negative && !signed) return null
            if (negative) value = value.drop(1)
            val parts = value.replace(',', '.').split('.')
            if (parts.size > 2 || parts[0].isEmpty() || parts[0].length > 13 || !parts[0].all { it in '0'..'9' }) return null
            val decimals = parts.getOrNull(1)
            if (decimals != null && (decimals.isEmpty() || decimals.length > 2 || !decimals.all { it in '0'..'9' })) return null
            val cents = parts[0].toLong() * 100 + (decimals?.padEnd(2, '0')?.toLong() ?: 0L)
            return Amount(if (negative) -cents else cents)
        }

        private fun group(value: Long): String = value.toString().reversed().chunked(3).joinToString(" ").reversed()
    }
}

/** A share in hundredths of a percent (« 12,5 » is 1250), as a declaration publishes it. */
data class Percentage(val hundredths: Int) {
    fun toFrench(): String = (if (hundredths % 100 == 0) "${hundredths / 100}" else "${hundredths / 100},${(hundredths % 100).toString().padStart(2, '0').trimEnd('0')}") + " %"

    companion object {
        fun parse(text: String?): Percentage? {
            val value = text?.trim()?.removeSuffix("%")?.trim()?.replace(',', '.') ?: return null
            val parts = value.split('.')
            if (parts.size > 2 || parts[0].isEmpty() || parts[0].length > 3 || !parts[0].all { it in '0'..'9' }) return null
            val decimals = parts.getOrNull(1)
            if (decimals != null && (decimals.isEmpty() || decimals.length > 2 || !decimals.all { it in '0'..'9' })) return null
            val hundredths = parts[0].toInt() * 100 + (decimals?.padEnd(2, '0')?.toInt() ?: 0)
            return Percentage(hundredths).takeIf { hundredths <= 10_000 }
        }
    }
}

/** The day a register was last read, with its page: what lets a screen say « Rien de déclaré au … ». */
data class RegisterReading(val readOn: CivilDate, val url: String)

/** The assemblies and registers a declaration or a register belongs to. */
enum class Assembly(val tagValue: String) {
    NATIONAL_ASSEMBLY("assemblee"),
    SENATE("senat"),
    GOVERNMENT("gouvernement"),
    EUROPEAN_PARLIAMENT("parlement-europeen"),
    ;

    companion object {
        fun fromTag(value: String?): Assembly? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** The tags of the family « Argent et intérêts » (front matter key `x` becomes the tag `ppf-x`). */
object MoneyTags {
    // Scale (barème).
    const val MANDATE = "ppf-allowance-mandate"
    const val ALLOWANCE = "ppf-allowance-item"

    // Declarations of the HATVP.
    const val HATVP_DECLARATION = "ppf-hatvp-declaration"
    const val QUALITY = "ppf-declarant-quality"
    const val INCOME = "ppf-income"
    const val DIRECTORSHIP = "ppf-directorship"
    const val HOLDING = "ppf-holding"
    const val DECLARED_NONE = "ppf-declared-none"
    const val ASSET_TOTAL = "ppf-asset-total"

    // Registers.
    const val REGISTER_READ = "ppf-register-read"
    const val DEPORT = "ppf-deport"
    const val GIFT = "ppf-gift"
    const val MEETING = "ppf-meeting"
    const val RECONVERSION = "ppf-reconversion-opinion"

    // Campaign and party.
    const val CAMPAIGN_DECISION = "ppf-campaign-decision"
    const val CAMPAIGN_EXPENSES = "ppf-campaign-expenses"
    const val CAMPAIGN_REFUND = "ppf-campaign-refund"
    const val CAMPAIGN_CEILING = "ppf-campaign-ceiling"
    const val LOAN = "ppf-loan"
    const val PARTY_FLOW = "ppf-party-flow"

    // Parliamentary activity.
    const val ACTIVITY_ASSEMBLY = "ppf-activity-assembly"
    const val ACTIVITY_PERIOD = "ppf-activity-period"
    const val ACTIVITY_COUNT = "ppf-activity-count"
}

/** What every content of this package checks about its tags. */
internal object MoneyFields {
    /**
     * Pieces of a tag name that a content of this family must never carry: anything about the spouse, a name, an
     * address, an account, a bank, a relative, a private donor, a collaborator. A content with such a field is not read
     * at all.
     */
    private val FORBIDDEN = listOf(
        "spouse", "conjoint", "partner", "partenaire", "epoux", "epouse", "concubin",
        "name", "nom", "address", "adresse", "account", "compte", "iban", "bank", "banque", "family", "famille", "collaborat", "private-donor",
    )

    /** The tags every article carries, whatever its type. */
    private val COMMON = setOf("ppf-type", "ppf-origin", "ppf-status", "ppf-territory", "ppf-duration", VoirTags.SOURCE)

    /** True when every `ppf-` tag of [event] is one of [allowed] (or common) and none names a forbidden kind of data. */
    fun onlyAllowed(event: SignedEvent, allowed: Set<String>): Boolean = event.tags.filter { it.isNotEmpty() && it[0].startsWith("ppf-") }.all { tag ->
        val name = tag[0]
        (name in COMMON || name in allowed) && FORBIDDEN.none { name.contains(it) }
    }

    /** The single person of a content, linked to their sheet in « Voir » with the role `personne`. */
    fun person(event: SignedEvent): ContentAddress? = event.links(VoirTags.ROLE_PERSON).singleOrNull()

    /** `day | page (https)`; null when absent or not well formed. */
    fun registerReading(event: SignedEvent): RegisterReading? = event.fields(MoneyTags.REGISTER_READ).firstOrNull()?.let { f ->
        val day = CivilDate.parseIso(f.at(0)) ?: return null
        val url = f.at(1)?.takeIf(::isHttps) ?: return null
        RegisterReading(day, url)
    }

    fun isHttps(value: String): Boolean = value.startsWith("https://")
}
